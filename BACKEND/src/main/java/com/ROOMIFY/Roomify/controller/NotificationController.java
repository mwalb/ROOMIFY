package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.model.NotificationSubscription;
import com.ROOMIFY.Roomify.model.NotificationToken;
import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.repository.NotificationSubscriptionRepository;
import com.ROOMIFY.Roomify.repository.NotificationTokenRepository;
import com.ROOMIFY.Roomify.repository.RoomRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.FCMService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);

    @Autowired
    private FCMService fcmService;

    @Autowired
    private NotificationTokenRepository tokenRepository;

    @Autowired
    private NotificationSubscriptionRepository subscriptionRepository;

    @Autowired
    private com.ROOMIFY.Roomify.repository.InAppNotificationRepository inAppNotificationRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private com.ROOMIFY.Roomify.service.EmailService emailService;

    @Autowired
    private com.ROOMIFY.Roomify.service.NotificationService notificationService;

    @Autowired
    private com.ROOMIFY.Roomify.service.CurrentUserService currentUserService;

    private User getAuthenticatedUser() {
        return currentUserService.getCurrentUser();
    }

    /** Returns an error response unless the caller is the given user or an admin; otherwise null. */
    private <T> ResponseEntity<ApiResponse<T>> denyUnlessSelf(Long userId, T emptyValue) {
        User user = getAuthenticatedUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, emptyValue, "Authentication required"));
        }
        if (!currentUserService.isSelfOrAdmin(user, userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, emptyValue, "Access denied"));
        }
        return null;
    }

    private <T> ResponseEntity<ApiResponse<T>> denyUnlessAdmin() {
        User user = getAuthenticatedUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }
        if (!currentUserService.isAdmin(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Administrator access required"));
        }
        return null;
    }

    // REGISTER TOKEN (always bound to the authenticated user; the userId param is kept for client compatibility)
    @PostMapping("/register-token")
    public ResponseEntity<ApiResponse<Void>> registerToken(
            @RequestParam(required = false) Long userId,
            @RequestParam String fcmToken) {

        User currentUser = getAuthenticatedUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }
        if (userId != null && !userId.equals(currentUser.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Cannot register a token for another user"));
        }
        userId = currentUser.getId();

        String trimmedToken = fcmToken != null ? fcmToken.trim() : "";
        if (trimmedToken.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse<>(false, null, "FCM token is required"));
        }

        try {
            // Rebind if this device token was previously registered to another account on the same phone,
            // avoiding unique-constraint violations on notification_tokens.fcm_token.
            NotificationToken token = tokenRepository
                    .findByFcmToken(trimmedToken)
                    .orElseGet(() -> tokenRepository.findByUserId(currentUser.getId()).orElse(new NotificationToken()));

            token.setUserId(currentUser.getId());
            token.setFcmToken(trimmedToken);
            token.setActive(true);
            tokenRepository.save(token);

            // Keep users.fcm_token in sync as secondary fallback
            currentUser.setFcmToken(trimmedToken);
            userRepository.save(currentUser);

            return ResponseEntity.ok(
                    new ApiResponse<>(true, null, "Token saved")
            );

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    // SEND TO USER
    @PostMapping("/send-to-user")
    public ResponseEntity<ApiResponse<Void>> sendToUser(
            @RequestParam Long userId,
            @RequestParam String title,
            @RequestParam String body) {

        ResponseEntity<ApiResponse<Void>> denied = denyUnlessAdmin();
        if (denied != null) return denied;

        try {
            NotificationToken token = tokenRepository.findByUserId(userId)
                    .orElseThrow(() -> new RuntimeException("Token not found"));

            fcmService.sendNotificationToUser(
                    token.getFcmToken(),
                    title,
                    body,
                    new HashMap<>()
            );

            return ResponseEntity.ok(
                    new ApiResponse<>(true, null, "Sent")
            );

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    // ROOM NOTIFICATION
    @PostMapping("/send-room-notification")
    public ResponseEntity<ApiResponse<Void>> sendRoomNotification(@RequestParam Long roomId) {

        try {
            Room room = roomRepository.findById(roomId)
                    .orElseThrow(() -> new RuntimeException("Room not found"));

            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            if (!currentUserService.canManageRoom(currentUser, room)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied"));
            }

            List<NotificationToken> tokens = tokenRepository.findAll();

            for (NotificationToken t : tokens) {
                fcmService.sendNotificationToUser(
                        t.getFcmToken(),
                        "New Room Available",
                        room.getTitle(),
                        Map.of("type", "new_room", "roomId", String.valueOf(roomId))
                );
            }

            return ResponseEntity.ok(
                    new ApiResponse<>(true, null, "Notifications sent")
            );

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    // NOTIFY ME SUBSCRIPTION
    @PostMapping("/subscribe")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> subscribeToProperty(@RequestParam Long propertyId) {
        try {
            User user = getAuthenticatedUser();
            if (user == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to subscribe for notifications"));
            }
            
            Room room = roomRepository.findById(propertyId).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Property not found"));
            }

            if (subscriptionRepository.existsByUserIdAndPropertyId(user.getId(), propertyId)) {
                // Ensure owner is notified even if duplicate click
                notificationService.notifyOwnerWaitingTenant(room, user);
                return ResponseEntity.ok(new ApiResponse<>(true, null, "Already subscribed to notifications for this property"));
            }

            NotificationSubscription sub = new NotificationSubscription(user.getId(), propertyId);
            subscriptionRepository.save(sub);

            // Notify owner that a prospective tenant is waiting for this property
            notificationService.notifyOwnerWaitingTenant(room, user);

            return ResponseEntity.ok(new ApiResponse<>(true, null, "Successfully subscribed to availability notifications"));
        } catch (Exception e) {
            log.error("Failed to subscribe to propertyId={}: {}", propertyId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    @GetMapping("/subscribed")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Boolean>> checkSubscription(@RequestParam Long propertyId) {
        try {
            User user = getAuthenticatedUser();
            if (user == null) {
                return ResponseEntity.ok(new ApiResponse<>(true, false, "Not authenticated"));
            }
            boolean subscribed = subscriptionRepository.existsByUserIdAndPropertyId(user.getId(), propertyId);
            return ResponseEntity.ok(new ApiResponse<>(true, subscribed, "Subscription status retrieved"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, false, "Error: " + e.getMessage()));
        }
    }

    // ==========================================
    // IN-APP NOTIFICATIONS
    // ==========================================

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<com.ROOMIFY.Roomify.model.InAppNotification>>> getUserNotifications(@PathVariable Long userId) {
        ResponseEntity<ApiResponse<List<com.ROOMIFY.Roomify.model.InAppNotification>>> denied = denyUnlessSelf(userId, new ArrayList<>());
        if (denied != null) return denied;
        try {
            List<com.ROOMIFY.Roomify.model.InAppNotification> list = inAppNotificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
            return ResponseEntity.ok(new ApiResponse<>(true, list, "Notifications retrieved"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(new ApiResponse<>(false, new ArrayList<>(), e.getMessage()));
        }
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markAsRead(@PathVariable Long id) {
        User currentUser = getAuthenticatedUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required"));
        }
        try {
            com.ROOMIFY.Roomify.model.InAppNotification n = inAppNotificationRepository.findById(id).orElse(null);
            if (n == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Notification not found"));
            }
            if (!currentUserService.isSelfOrAdmin(currentUser, n.getUserId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied"));
            }
            n.setRead(true);
            inAppNotificationRepository.save(n);
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Marked as read"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @PutMapping("/user/{userId}/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(@PathVariable Long userId) {
        ResponseEntity<ApiResponse<Void>> denied = denyUnlessSelf(userId, null);
        if (denied != null) return denied;
        try {
            List<com.ROOMIFY.Roomify.model.InAppNotification> list = inAppNotificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
            for (com.ROOMIFY.Roomify.model.InAppNotification n : list) {
                if (!n.isRead()) {
                    n.setRead(true);
                    inAppNotificationRepository.save(n);
                }
            }
            return ResponseEntity.ok(new ApiResponse<>(true, null, "All marked as read"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @GetMapping("/user/{userId}/unread-count")
    public ResponseEntity<ApiResponse<Long>> getUnreadCount(@PathVariable Long userId) {
        ResponseEntity<ApiResponse<Long>> denied = denyUnlessSelf(userId, 0L);
        if (denied != null) return denied;
        try {
            long count = inAppNotificationRepository.countByUserIdAndIsReadFalse(userId);
            return ResponseEntity.ok(new ApiResponse<>(true, count, "Unread count retrieved"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(new ApiResponse<>(false, 0L, e.getMessage()));
        }
    }

    // GET NOTIFIED USERS FOR OWNER
    @GetMapping("/owner/{ownerId}/notified-users")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<User>>> getOwnerNotifiedUsers(@PathVariable Long ownerId) {
        ResponseEntity<ApiResponse<List<User>>> denied = denyUnlessSelf(ownerId, null);
        if (denied != null) return denied;
        try {
            List<Room> ownerRooms = roomRepository.findByPostedBy(ownerId);
            Set<Long> userIds = new HashSet<>();
            for (Room room : ownerRooms) {
                List<NotificationSubscription> subs = subscriptionRepository.findByPropertyId(room.getId());
                for (NotificationSubscription sub : subs) {
                    userIds.add(sub.getUserId());
                }
            }
            List<User> users = userIds.isEmpty() ? Collections.emptyList() : userRepository.findAllById(userIds);
            return ResponseEntity.ok(new ApiResponse<>(true, users, "Notified users retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // BROADCAST ALERT TO ALL NOTIFIED USERS
    @PostMapping("/owner/{ownerId}/broadcast")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> broadcastToNotifiedUsers(
            @PathVariable Long ownerId,
            @RequestParam String title,
            @RequestParam String message) {
        ResponseEntity<ApiResponse<Map<String, Object>>> denied = denyUnlessSelf(ownerId, null);
        if (denied != null) return denied;
        try {
            List<Room> ownerRooms = roomRepository.findByPostedBy(ownerId);
            Set<Long> userIds = new HashSet<>();
            for (Room room : ownerRooms) {
                List<NotificationSubscription> subs = subscriptionRepository.findByPropertyId(room.getId());
                for (NotificationSubscription sub : subs) {
                    if (sub.getUserId() != null) {
                        userIds.add(sub.getUserId());
                    }
                }
            }

            if (userIds.isEmpty()) {
                Map<String, Object> emptyResult = new HashMap<>();
                emptyResult.put("emailsSentCount", 0);
                emptyResult.put("failedCount", 0);
                emptyResult.put("failedDetails", "No subscribed users found");
                emptyResult.put("lastNotifiedTimestamp", java.time.LocalDateTime.now().toString());
                emptyResult.put("status", "SUCCESS");
                return ResponseEntity.ok(new ApiResponse<>(true, emptyResult, "No subscribers found to send alerts to."));
            }

            List<User> targetUsers = userRepository.findAllById(userIds);
            int emailsSentCount = 0;
            int failedCount = 0;
            List<String> failedDetails = new ArrayList<>();

            for (User user : targetUsers) {
                // 1. In-app and push notification
                notificationService.sendInAppAndPush(user.getId(), title, message, "OWNER_BROADCAST", ownerId);

                // 2. Real email sending via EmailService
                if (user.getEmail() != null && !user.getEmail().isBlank() && user.getEmail().contains("@")) {
                    String htmlContent = emailService.buildAvailabilityAlertEmail(
                            user.getName() != null ? user.getName() : "Roomify Member",
                            title,
                            0.0,
                            message
                    );

                    boolean sent = emailService.sendEmail(
                            user.getEmail(),
                            user.getName() != null ? user.getName() : "Roomify User",
                            "ROOMIFY Alert: " + title,
                            htmlContent
                    );

                    if (sent) {
                        emailsSentCount++;
                    } else {
                        failedCount++;
                        failedDetails.add("Failed to deliver email to subscriber #" + user.getId());
                    }
                } else {
                    failedCount++;
                    failedDetails.add("User #" + user.getId() + " does not have a valid email address");
                }
            }

            String timestamp = java.time.LocalDateTime.now().toString();
            String overallStatus = (failedCount == 0) ? "SUCCESS" : (emailsSentCount > 0 ? "PARTIAL_FAILURE" : "FAILURE");

            Map<String, Object> resultMap = new HashMap<>();
            resultMap.put("emailsSentCount", emailsSentCount);
            resultMap.put("failedCount", failedCount);
            resultMap.put("failedDetails", failedDetails.isEmpty() ? null : String.join("; ", failedDetails));
            resultMap.put("lastNotifiedTimestamp", timestamp);
            resultMap.put("status", overallStatus);

            String statusMessage = "Broadcast alert completed. Sent: " + emailsSentCount + ", Failed: " + failedCount;
            return ResponseEntity.ok(new ApiResponse<>(true, resultMap, statusMessage));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // TEST EMAIL ENDPOINT (BREVO SMTP / REST API) - Supports both GET and POST
    @RequestMapping(value = "/test-email", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<ApiResponse<String>> testEmail(@RequestBody(required = false) Map<String, String> body,
                                                         @RequestParam(required = false) String email) {
        ResponseEntity<ApiResponse<String>> denied = denyUnlessAdmin();
        if (denied != null) return denied;
        try {
            String targetEmail = email;
            if (targetEmail == null && body != null) {
                targetEmail = body.get("email");
            }
            if (targetEmail == null || targetEmail.isBlank()) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Recipient email is required"));
            }

            String html = emailService.buildWelcomeEmail("Valued Roomify User", "TENANT");
            boolean sent = emailService.sendEmail(targetEmail, "Valued Roomify User", "ROOMIFY - Test Brevo Email Delivery", html);

            if (sent) {
                return ResponseEntity.ok(new ApiResponse<>(true, "Success", "Test email dispatched successfully to " + targetEmail));
            } else {
                String detail = emailService.getLastDeliveryStatus();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(new ApiResponse<>(false, detail, "Failed to dispatch email. Brevo reported: " + detail));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error dispatching test email: " + e.getMessage()));
        }
    }
}
