package com.ROOMIFY.Roomify.service;

import com.ROOMIFY.Roomify.model.*;
import com.ROOMIFY.Roomify.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    @Autowired
    private EmailService emailService;

    @Autowired
    private InAppNotificationRepository inAppNotificationRepository;

    @Autowired
    private NotificationTokenRepository tokenRepository;

    @Autowired
    private NotificationSubscriptionRepository subscriptionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private FCMService fcmService;

    @Autowired
    private SmsService smsService;

    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;

    @Value("${roomify.auth.login-alert-email.enabled:false}")
    private boolean loginAlertEmailEnabled;

    // =========================================================================
    // Core Dispatcher: In-App DB + WebSocket + FCM Push
    // =========================================================================

    public InAppNotification sendInAppAndPush(Long userId, String title, String message, String type, Long referenceId) {
        return sendInAppAndPush(userId, title, message, type, referenceId, null);
    }

    public InAppNotification sendInAppAndPush(
            Long userId,
            String title,
            String message,
            String type,
            Long referenceId,
            Map<String, String> extraData) {
        if (userId == null) return null;

        InAppNotification notification = new InAppNotification(userId, title, message, type, referenceId);
        try {
            notification = inAppNotificationRepository.save(notification);

            // WebSocket broadcast for instant in-app update
            if (messagingTemplate != null) {
                try {
                    messagingTemplate.convertAndSend("/topic/notifications/" + userId, notification);
                } catch (Exception wsEx) {
                    log.warn("WebSocket broadcast warning for userId={}: {}", userId, wsEx.getMessage());
                }
            }

            // High-priority FCM push across all active device tokens + User.fcmToken fallback
            try {
                Set<String> targetTokens = new LinkedHashSet<>();
                List<NotificationToken> registered = tokenRepository.findAllByUserId(userId);
                for (NotificationToken t : registered) {
                    if (t.isActive() && t.getFcmToken() != null && !t.getFcmToken().isBlank()) {
                        targetTokens.add(t.getFcmToken().trim());
                    }
                }
                userRepository.findById(userId).ifPresent(u -> {
                    if (u.getFcmToken() != null && !u.getFcmToken().isBlank()) {
                        targetTokens.add(u.getFcmToken().trim());
                    }
                });

                if (!targetTokens.isEmpty()) {
                    long unreadNotifs = 0L;
                    long unreadChats = 0L;
                    try {
                        unreadNotifs = inAppNotificationRepository.countByUserIdAndIsReadFalse(userId);
                        unreadChats = chatMessageRepository.countByReceiverIdAndIsReadFalse(userId);
                    } catch (Exception ignored) {}
                    long totalBadge = Math.max(1L, unreadNotifs + unreadChats);

                    Map<String, String> payload = new HashMap<>();
                    payload.put("type", type != null ? type : "GENERAL");
                    payload.put("referenceId", referenceId != null ? referenceId.toString() : "");
                    payload.put("badgeCount", String.valueOf(totalBadge));
                    if (notification.getId() != null) {
                        payload.put("notificationId", notification.getId().toString());
                    }
                    if (extraData != null) {
                        extraData.forEach((k, v) -> {
                            if (k != null && v != null) payload.put(k, v);
                        });
                    }
                    for (String token : targetTokens) {
                        fcmService.sendNotificationToUser(token, title, message, payload);
                    }
                }
            } catch (Exception pushEx) {
                log.warn("FCM push warning for userId={}: {}", userId, pushEx.getMessage());
            }

        } catch (Exception e) {
            log.warn("Failed to save in-app notification for userId={}: {}", userId, e.getMessage());
        }

        return notification;
    }

    // =========================================================================
    // User Lifecycle Notifications
    // =========================================================================

    @Async
    public void notifyUserRegistered(User user) {
        if (user == null || user.getEmail() == null) return;

        try {
            // 1. In-App Notification
            sendInAppAndPush(
                    user.getId(),
                    "Welcome to ROOMIFY!",
                    "Your account has been successfully created. Explore properties or list yours today!",
                    "SYSTEM",
                    user.getId()
            );

            // 2. Welcome Email
            String html = emailService.buildWelcomeEmail(
                    user.getName() != null ? user.getName() : "Roomify Member",
                    user.getRole() != null ? user.getRole().name() : "TENANT"
            );
            emailService.sendEmail(user.getEmail(), user.getName(), "Welcome to ROOMIFY!", html);

            // 3. Mark welcomeSent as true in database
            user.setWelcomeSent(true);
            userRepository.save(user);
            log.info("Welcome notification & email dispatched for userId={}", user.getId());

        } catch (Exception e) {
            log.error("Error in notifyUserRegistered for userId={}: {}", user.getId(), e.getMessage(), e);
        }
    }

    @Async
    public void notifyUserLogin(User user, String ipAddress, String userAgent) {
        if (user == null || user.getEmail() == null) return;

        try {
            // First time login check: If user hasn't received a welcome email yet (including first-time Google sign-ins), send it first!
            if (!Boolean.TRUE.equals(user.getWelcomeSent())) {
                notifyUserRegistered(user);
            }

            // 1. In-App Notification (so user sees their active session alert)
            sendInAppAndPush(
                    user.getId(),
                    "New Sign-In Detected",
                    "You recently signed in to your ROOMIFY account.",
                    "SECURITY",
                    user.getId()
            );

            // 2. Security Login Alert Email (disabled on routine logins unless explicitly enabled)
            if (loginAlertEmailEnabled) {
                String timestamp = java.time.LocalDateTime.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss"));
                String html = emailService.buildLoginAlertEmail(
                        user.getName() != null ? user.getName() : "Roomify Member",
                        ipAddress,
                        userAgent,
                        timestamp
                );
                emailService.sendEmail(
                        user.getEmail(),
                        user.getName(),
                        "ROOMIFY - Security Alert: New Sign-in Detected",
                        html
                );
            } else {
                log.debug("Skipping routine login alert email for userId={}", user.getId());
            }
        } catch (Exception e) {
            log.error("Error in notifyUserLogin for userId={}: {}", user.getId(), e.getMessage(), e);
        }
    }

    @Async
    public void sendPasswordResetCode(User user, String resetCode) {
        if (user == null || user.getEmail() == null) return;

        try {
            // 1. Background push + in-app security notice (mirrors email without leaking code on lockscreen)
            sendInAppAndPush(
                    user.getId(),
                    "Password Reset Requested",
                    "A password reset code has been sent to your email. If this wasn't you, secure your account.",
                    "SECURITY",
                    user.getId()
            );

            // 2. Original email delivery (unchanged)
            String html = emailService.buildPasswordResetEmail(
                    user.getName() != null ? user.getName() : "Roomify User",
                    resetCode
            );
            emailService.sendEmail(user.getEmail(), user.getName(), "ROOMIFY - Password Reset Code", html);
        } catch (Exception e) {
            log.error("Error in sendPasswordResetCode for userId={}: {}", user.getId(), e.getMessage(), e);
        }
    }

    public static class OtpDeliveryResult {
        private final boolean smsSent;
        private final boolean pushSent;
        private final boolean emailSent;

        public OtpDeliveryResult(boolean smsSent, boolean pushSent, boolean emailSent) {
            this.smsSent = smsSent;
            this.pushSent = pushSent;
            this.emailSent = emailSent;
        }

        public boolean isSmsSent() {
            return smsSent;
        }

        public boolean isPushSent() {
            return pushSent;
        }

        public boolean isEmailSent() {
            return emailSent;
        }

        public boolean hasAnyDelivery() {
            return smsSent || pushSent || emailSent;
        }

        public String channelSummary() {
            List<String> channels = new ArrayList<>();
            if (smsSent) channels.add("SMS");
            if (pushSent) channels.add("App Push");
            if (emailSent) channels.add("Email");
            return String.join(" & ", channels);
        }
    }

    public OtpDeliveryResult sendPhoneLoginOtp(User user, String otpCode) {
        if (user == null || otpCode == null || otpCode.isBlank()) {
            return new OtpDeliveryResult(false, false, false);
        }

        boolean smsSent = false;
        boolean pushSent = false;
        boolean emailSent = false;

        // 1. Self-hosted SIM / HTTP SMS Gateway (zero 3rd-party SaaS)
        try {
            if (user.getPhone() != null && !user.getPhone().isBlank()) {
                String smsBody = "ROOMIFY login code: " + otpCode + " (valid for 10 minutes). Do not share this code.";
                smsSent = smsService.sendSms(user.getPhone(), smsBody);
            }
        } catch (Exception e) {
            log.warn("Phone OTP SMS dispatch failed for userId={}: {}", user.getId(), e.getMessage());
        }

        // 2. Push notification via registered device token (if Firebase is active)
        try {
            String fcmToken = user.getFcmToken();
            if ((fcmToken == null || fcmToken.isBlank()) && user.getId() != null) {
                fcmToken = tokenRepository.findByUserId(user.getId())
                        .filter(NotificationToken::isActive)
                        .map(NotificationToken::getFcmToken)
                        .orElse(null);
            }
            if (fcmToken != null && !fcmToken.isBlank()) {
                pushSent = fcmService.sendNotificationToUserWithResult(
                        fcmToken,
                        "ROOMIFY Login Code: " + otpCode,
                        "Enter code " + otpCode + " to sign in. Valid for 10 minutes.",
                        Map.of("type", "PHONE_OTP_LOGIN", "userId", user.getId() != null ? user.getId().toString() : "")
                );
            }
        } catch (Exception e) {
            log.warn("Phone OTP push dispatch failed for userId={}: {}", user.getId(), e.getMessage());
        }

        // 3. Fallback to real account email only when SMS was not sent (skip @roomify.local / @dalali.local)
        if (!smsSent) {
            try {
                String email = user.getEmail() != null ? user.getEmail().trim() : "";
                String lowerEmail = email.toLowerCase(Locale.ROOT);
                boolean hasRealEmail = !email.isBlank()
                        && email.contains("@")
                        && !lowerEmail.endsWith("@roomify.local")
                        && !lowerEmail.endsWith("@dalali.local");
                if (hasRealEmail) {
                    String html = emailService.buildPhoneLoginOtpEmail(
                            user.getName() != null ? user.getName() : "Roomify Member",
                            otpCode
                    );
                    emailSent = emailService.sendEmail(email, user.getName(), "ROOMIFY - Your Phone Login Code", html);
                }
            } catch (Exception e) {
                log.warn("Phone OTP email dispatch failed for userId={}: {}", user.getId(), e.getMessage());
            }
        }

        return new OtpDeliveryResult(smsSent, pushSent, emailSent);
    }

    @Async
    public void notifyUserAccountStatus(User user, String status, String reason) {
        if (user == null || user.getEmail() == null) return;

        try {
            boolean isVerified = "VERIFIED".equalsIgnoreCase(status) || "ACTIVE".equalsIgnoreCase(status);
            String title = isVerified ? "Account Verified!" : "Account Notice";
            String msg = isVerified ? "Your ROOMIFY account has been officially verified." : "Your account status has been updated: " + reason;

            sendInAppAndPush(user.getId(), title, msg, "SYSTEM", user.getId());

            String html = emailService.buildUserAccountStatusEmail(
                    user.getName() != null ? user.getName() : "Roomify Member",
                    status,
                    reason
            );
            emailService.sendEmail(user.getEmail(), user.getName(), title, html);

        } catch (Exception e) {
            log.error("Error in notifyUserAccountStatus for userId={}: {}", user.getId(), e.getMessage(), e);
        }
    }

    // =========================================================================
    // Booking Lifecycle Notifications
    // =========================================================================

    @Async
    public void notifyBookingCreated(Booking booking) {
        if (booking == null) return;

        try {
            User tenant = booking.getUser();
            Room room = booking.getRoom();
            String roomTitle = room != null ? room.getTitle() : "Property Listing";
            String startDateStr = booking.getStartDate() != null ? booking.getStartDate().toLocalDate().toString() : "TBD";
            String endDateStr = booking.getEndDate() != null ? booking.getEndDate().toLocalDate().toString() : "TBD";
            double total = booking.getTotalPrice() != null ? booking.getTotalPrice() : 0.0;

            // 1. Notify Tenant (Confirmation)
            if (tenant != null) {
                sendInAppAndPush(
                        tenant.getId(),
                        "Booking Request Sent",
                        "Your request for '" + roomTitle + "' has been submitted and is pending review.",
                        "BOOKING",
                        booking.getId()
                );

                if (tenant.getEmail() != null) {
                    String tenantHtml = emailService.buildBookingConfirmedForTenant(
                            tenant.getName() != null ? tenant.getName() : "Tenant",
                            roomTitle,
                            startDateStr,
                            endDateStr,
                            total
                    );
                    emailService.sendEmail(tenant.getEmail(), tenant.getName(), "Booking Submitted: " + roomTitle, tenantHtml);
                }
            }

            // 2. Notify Owner (Action Required)
            if (room != null && room.getPostedBy() != null) {
                User owner = userRepository.findById(room.getPostedBy()).orElse(null);
                String tenantName = tenant != null && tenant.getName() != null ? tenant.getName() : "A Tenant";
                String ownerEmail = owner != null ? owner.getEmail() : room.getContactEmail();
                String ownerName = owner != null && owner.getName() != null ? owner.getName() : (room.getOwnerName() != null ? room.getOwnerName() : "Property Owner");

                sendInAppAndPush(
                        room.getPostedBy(),
                        "New Booking Request",
                        tenantName + " requested to book '" + roomTitle + "' for TSH " + String.format("%,.0f", total),
                        "BOOKING",
                        booking.getId()
                );

                if (ownerEmail != null && !ownerEmail.isBlank()) {
                    String ownerHtml = emailService.buildBookingRequestEmail(
                            ownerName,
                            tenantName,
                            roomTitle,
                            startDateStr,
                            endDateStr,
                            total,
                            booking.getId()
                    );
                    emailService.sendEmail(ownerEmail, ownerName, "New Booking Request: " + roomTitle, ownerHtml);
                }
            }

            // If Dalali is managing this listing separately
            if (room != null && room.getDalaliId() != null && room.getDalaliId() > 0) {
                userRepository.findById(room.getDalaliId()).ifPresent(dalali -> {
                    String tenantName = tenant != null && tenant.getName() != null ? tenant.getName() : "A Tenant";
                    sendInAppAndPush(
                            dalali.getId(),
                            "New Managed Listing Booking",
                            tenantName + " requested to book your managed listing '" + roomTitle + "'",
                            "BOOKING",
                            booking.getId()
                    );
                    if (dalali.getEmail() != null) {
                        String dalaliHtml = emailService.buildBookingRequestEmail(
                                dalali.getName() != null ? dalali.getName() : "Dalali Partner",
                                tenantName,
                                roomTitle,
                                startDateStr,
                                endDateStr,
                                total,
                                booking.getId()
                        );
                        emailService.sendEmail(dalali.getEmail(), dalali.getName(), "New Managed Booking Request: " + roomTitle, dalaliHtml);
                    }
                });
            }

        } catch (Exception e) {
            log.error("Error in notifyBookingCreated for bookingId={}: {}", booking.getId(), e.getMessage(), e);
        }
    }

    @Async
    public void notifyBookingStatusUpdated(Booking booking, String status, String note) {
        if (booking == null) return;

        try {
            User tenant = booking.getUser();
            Room room = booking.getRoom();
            String roomTitle = room != null ? room.getTitle() : "Property";

            if (tenant != null) {
                boolean isAccepted = "ACCEPTED".equalsIgnoreCase(status) || "CONFIRMED".equalsIgnoreCase(status);
                String title = isAccepted ? "Booking Accepted! 🎉" : "Booking Update";
                String msg = isAccepted
                        ? "Your booking for '" + roomTitle + "' has been ACCEPTED by the owner!"
                        : "Your booking for '" + roomTitle + "' was not accepted." + (note != null ? " Reason: " + note : "");

                sendInAppAndPush(tenant.getId(), title, msg, "BOOKING", booking.getId());

                if (tenant.getEmail() != null) {
                    String html = emailService.buildBookingStatusEmail(
                            tenant.getName() != null ? tenant.getName() : "Tenant",
                            roomTitle,
                            status,
                            note
                    );
                    emailService.sendEmail(tenant.getEmail(), tenant.getName(), title + ": " + roomTitle, html);
                }
            }

        } catch (Exception e) {
            log.error("Error in notifyBookingStatusUpdated for bookingId={}: {}", booking.getId(), e.getMessage(), e);
        }
    }

    @Async
    public void notifyBookingCancelled(Booking booking) {
        if (booking == null) return;

        try {
            User tenant = booking.getUser();
            Room room = booking.getRoom();
            String roomTitle = room != null ? room.getTitle() : "Property";
            String tenantName = tenant != null && tenant.getName() != null ? tenant.getName() : "A Tenant";

            if (room != null && room.getPostedBy() != null) {
                User owner = userRepository.findById(room.getPostedBy()).orElse(null);
                String ownerEmail = owner != null ? owner.getEmail() : room.getContactEmail();
                String ownerName = owner != null && owner.getName() != null ? owner.getName() : (room.getOwnerName() != null ? room.getOwnerName() : "Property Owner");

                sendInAppAndPush(
                        room.getPostedBy(),
                        "Booking Cancelled",
                        "The booking for '" + roomTitle + "' by " + tenantName + " was cancelled. The room is available again.",
                        "BOOKING",
                        booking.getId()
                );

                if (ownerEmail != null && !ownerEmail.isBlank()) {
                    String html = emailService.buildBookingCancelledEmail(
                            ownerName,
                            tenantName,
                            roomTitle
                    );
                    emailService.sendEmail(ownerEmail, ownerName, "Booking Cancelled: " + roomTitle, html);
                }
            }

        } catch (Exception e) {
            log.error("Error in notifyBookingCancelled for bookingId={}: {}", booking.getId(), e.getMessage(), e);
        }
    }

    // =========================================================================
    // Property Lifecycle Notifications
    // =========================================================================

    @Async
    public void notifyPropertyStatusUpdated(Room room, String status, String reason) {
        if (room == null || room.getPostedBy() == null) return;

        try {
            User owner = userRepository.findById(room.getPostedBy()).orElse(null);
            String ownerEmail = owner != null ? owner.getEmail() : room.getContactEmail();
            String ownerName = owner != null && owner.getName() != null ? owner.getName() : (room.getOwnerName() != null ? room.getOwnerName() : "Property Owner");

            boolean isApproved = "VERIFIED".equalsIgnoreCase(status) || "APPROVED".equalsIgnoreCase(status);
            String title = isApproved ? "Property Verified! ✅" : "Property Verification Update";
            String msg = isApproved
                    ? "Congratulations! Your property '" + room.getTitle() + "' has been verified and published."
                    : "Your property '" + room.getTitle() + "' requires changes: " + (reason != null ? reason : "Please review details.");

            Map<String, String> propMeta = new HashMap<>();
            propMeta.put("roomId", room.getId() != null ? room.getId().toString() : "");
            propMeta.put("roomTitle", room.getTitle() != null ? room.getTitle() : "");
            propMeta.put("status", status != null ? status : "");

            sendInAppAndPush(room.getPostedBy(), title, msg, "PROPERTY", room.getId(), propMeta);

            if (ownerEmail != null && !ownerEmail.isBlank()) {
                String html = emailService.buildPropertyStatusEmail(
                        ownerName,
                        room.getTitle(),
                        status,
                        reason
                );
                emailService.sendEmail(ownerEmail, ownerName, title + ": " + room.getTitle(), html);
            }

            // When a room is newly verified & available, alert nearby room-seekers in the background
            if (isApproved && ("AVAILABLE".equalsIgnoreCase(room.getStatus()) || room.isAvailable())) {
                notifyNearbyRoomPosted(room);
            }

        } catch (Exception e) {
            log.error("Error in notifyPropertyStatusUpdated for roomId={}: {}", room.getId(), e.getMessage(), e);
        }
    }

    @Async
    public void notifyNearbyRoomPosted(Room room) {
        if (room == null || room.getId() == null) return;
        if (!"AVAILABLE".equalsIgnoreCase(room.getStatus()) && !room.isAvailable()) return;

        try {
            Long posterId = room.getPostedBy();
            Double roomLat = room.getLatitude();
            Double roomLng = room.getLongitude();
            boolean hasRoomCoords = roomLat != null && roomLng != null && (roomLat != 0.0 || roomLng != 0.0);

            String roomAddress = room.getAddress() != null ? room.getAddress().trim() : "";
            String roomAddressLower = roomAddress.toLowerCase(Locale.ROOT);
            String roomTitle = room.getTitle() != null && !room.getTitle().isBlank() ? room.getTitle().trim() : "New Room";
            String priceText = room.getPrice() > 0
                    ? "TSH " + String.format(Locale.US, "%,.0f", room.getPrice()) + "/mo"
                    : "Available now";

            // Collect active push-token userIds so mobile users without saved GPS still receive alerts
            Set<Long> activeTokenUserIds = new HashSet<>();
            try {
                for (NotificationToken nt : tokenRepository.findAllActiveTokens()) {
                    if (nt.getUserId() != null) activeTokenUserIds.add(nt.getUserId());
                }
            } catch (Exception ignored) {}

            List<User> allUsers = userRepository.findAll();
            int notifiedCount = 0;
            final int MAX_NEARBY_ALERTS = 300;
            final double NEARBY_RADIUS_KM = 18.0;

            for (User candidate : allUsers) {
                if (notifiedCount >= MAX_NEARBY_ALERTS) break;
                if (candidate == null || candidate.getId() == null) continue;
                if (posterId != null && posterId.equals(candidate.getId())) continue;
                if ("SUSPENDED".equalsIgnoreCase(candidate.getStatus()) || "DELETED".equalsIgnoreCase(candidate.getStatus())) {
                    continue;
                }

                UserRole role = candidate.getRole();
                boolean isSeekerRole = role == null || role == UserRole.TENANT || role == UserRole.USER;
                boolean hasToken = activeTokenUserIds.contains(candidate.getId())
                        || (candidate.getFcmToken() != null && !candidate.getFcmToken().isBlank());

                Double distanceKm = null;
                if (hasRoomCoords && candidate.getLatitude() != null && candidate.getLongitude() != null
                        && (candidate.getLatitude() != 0.0 || candidate.getLongitude() != 0.0)) {
                    distanceKm = haversineKm(roomLat, roomLng, candidate.getLatitude(), candidate.getLongitude());
                }

                boolean isWithinRadius = distanceKm != null && distanceKm <= NEARBY_RADIUS_KM;
                boolean matchesArea = !roomAddressLower.isBlank() && matchesUserArea(candidate, roomAddressLower);

                // Notify users who are geographically nearby, in the matching area, or active room-seekers with push tokens
                if (!isWithinRadius && !matchesArea && !(isSeekerRole && hasToken)) {
                    continue;
                }

                String title;
                if (isWithinRadius) {
                    title = String.format(Locale.US, "New Room Nearby (%.1f km)", distanceKm);
                } else if (!roomAddress.isBlank()) {
                    String shortArea = roomAddress.contains(",") ? roomAddress.substring(0, roomAddress.indexOf(',')).trim() : roomAddress;
                    title = "New Room in " + (shortArea.length() > 26 ? shortArea.substring(0, 26) : shortArea);
                } else {
                    title = "New Room Posted";
                }

                String body = roomTitle + " • " + priceText
                        + (!roomAddress.isBlank() ? " • " + roomAddress : "");

                Map<String, String> meta = new HashMap<>();
                meta.put("roomId", room.getId().toString());
                meta.put("roomTitle", roomTitle);
                meta.put("roomAddress", roomAddress);
                meta.put("roomPrice", String.valueOf((long) room.getPrice()));
                if (distanceKm != null) {
                    meta.put("distanceKm", String.format(Locale.US, "%.1f", distanceKm));
                }

                sendInAppAndPush(candidate.getId(), title, body, "NEARBY_ROOM", room.getId(), meta);
                notifiedCount++;
            }

            log.info("Nearby room push dispatched for roomId={} to {} users", room.getId(), notifiedCount);
        } catch (Exception e) {
            log.error("Error in notifyNearbyRoomPosted for roomId={}: {}", room.getId(), e.getMessage(), e);
        }
    }

    private boolean matchesUserArea(User user, String roomAddressLower) {
        List<String> userAreas = Arrays.asList(
                user.getLocationArea(),
                user.getLocalAuthorityArea(),
                user.getLocalAuthorityWard(),
                user.getLocalAuthorityDistrict(),
                user.getLocalAuthorityRegion()
        );
        for (String area : userAreas) {
            if (area != null && area.trim().length() >= 3) {
                String token = area.trim().toLowerCase(Locale.ROOT);
                if (roomAddressLower.contains(token)) {
                    return true;
                }
            }
        }
        return false;
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    @Async
    public void notifyRoomAvailable(Room room) {
        if (room == null || room.getId() == null) return;

        try {
            List<NotificationSubscription> subs = subscriptionRepository.findByPropertyId(room.getId());
            if (subs == null || subs.isEmpty()) return;

            Map<String, String> meta = new HashMap<>();
            meta.put("roomId", room.getId().toString());
            meta.put("roomTitle", room.getTitle() != null ? room.getTitle() : "");
            meta.put("roomAddress", room.getAddress() != null ? room.getAddress() : "");

            for (NotificationSubscription sub : subs) {
                if (sub.getUserId() == null) continue;

                userRepository.findById(sub.getUserId()).ifPresent(user -> {
                    String title = "Available Now: " + room.getTitle();
                    String msg = "The property '" + room.getTitle() + "' you subscribed to is now available for rent!";

                    sendInAppAndPush(user.getId(), title, msg, "NEARBY_ROOM", room.getId(), meta);

                    if (user.getEmail() != null) {
                        String html = emailService.buildAvailabilityAlertEmail(
                                user.getName() != null ? user.getName() : "Roomify Member",
                                room.getTitle(),
                                room.getPrice() > 0 ? room.getPrice() : 0.0,
                                (room.getAddress() != null && !room.getAddress().isBlank()) ? room.getAddress() : "Tanzania"
                        );
                        emailService.sendEmail(user.getEmail(), user.getName(), title, html);
                    }
                });
            }

        } catch (Exception e) {
            log.error("Error in notifyRoomAvailable for roomId={}: {}", room.getId(), e.getMessage(), e);
        }
    }

    @Async
    public void notifyOwnerWaitingTenant(Room room, User tenant) {
        if (room == null || room.getId() == null) return;
        try {
            Long ownerId = room.getPostedBy();
            if (ownerId == null) return;

            User owner = userRepository.findById(ownerId).orElse(null);
            String tenantName = tenant != null && tenant.getName() != null ? tenant.getName() : "A prospective tenant";
            String roomTitle = room.getTitle() != null ? room.getTitle() : "Your Property";
            String title = "Tenant Waiting: " + roomTitle;
            String msg = tenantName + " requested to be notified as soon as '" + roomTitle + "' becomes vacant/open.";

            Map<String, String> meta = new HashMap<>();
            meta.put("roomId", room.getId().toString());
            meta.put("roomTitle", roomTitle);

            sendInAppAndPush(ownerId, title, msg, "PROPERTY_WAITLIST", room.getId(), meta);

            String ownerEmail = owner != null ? owner.getEmail() : room.getContactEmail();
            if (ownerEmail != null && !ownerEmail.isBlank()) {
                String ownerName = owner != null && owner.getName() != null ? owner.getName() : "Property Owner";
                String location = room.getAddress() != null && !room.getAddress().isBlank() ? room.getAddress() : "Tanzania";
                String html = emailService.buildTenantWaitingAlertEmail(ownerName, tenantName, roomTitle, location);
                emailService.sendEmail(ownerEmail, ownerName, title, html);
            }
        } catch (Exception e) {
            log.error("Error in notifyOwnerWaitingTenant for roomId={}: {}", room.getId(), e.getMessage(), e);
        }
    }

    // =========================================================================
    // Payment & Marketplace Order Notifications
    // =========================================================================

    @Async
    public void notifyPaymentEvent(Long userId, Long ownerId, Long paymentId, Long roomId, String title, String tenantBody, String ownerTitle, String ownerBody) {
        try {
            Map<String, String> meta = new HashMap<>();
            if (roomId != null) meta.put("roomId", roomId.toString());
            if (paymentId != null) meta.put("paymentId", paymentId.toString());

            if (userId != null && title != null && tenantBody != null) {
                sendInAppAndPush(userId, title, tenantBody, "PAYMENT", paymentId, meta);
            }
            if (ownerId != null && !ownerId.equals(userId) && ownerTitle != null && ownerBody != null) {
                sendInAppAndPush(ownerId, ownerTitle, ownerBody, "PAYMENT", paymentId, meta);
            }
        } catch (Exception e) {
            log.error("Error in notifyPaymentEvent for paymentId={}: {}", paymentId, e.getMessage(), e);
        }
    }

    @Async
    public void notifyMarketOrderEvent(Long buyerId, Long orderId, String title, String body) {
        try {
            if (buyerId != null) {
                sendInAppAndPush(buyerId, title, body, "ORDER", orderId);
            }
        } catch (Exception e) {
            log.error("Error in notifyMarketOrderEvent for orderId={}: {}", orderId, e.getMessage(), e);
        }
    }
}
