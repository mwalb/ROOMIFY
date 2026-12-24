package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.model.AuditLog;
import com.ROOMIFY.Roomify.model.Booking;
import com.ROOMIFY.Roomify.model.Shop;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.model.VerificationStatus;
import com.ROOMIFY.Roomify.repository.AuditLogRepository;
import com.ROOMIFY.Roomify.repository.BookingRepository;
import com.ROOMIFY.Roomify.repository.FurnitureRepository;
import com.ROOMIFY.Roomify.repository.RoomRepository;
import com.ROOMIFY.Roomify.repository.ShopRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin-management")
public class AdminManagementController {

    private static final Logger log = LoggerFactory.getLogger(AdminManagementController.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ShopRepository shopRepository;

    @Autowired
    private FurnitureRepository furnitureRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuditService auditService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private com.ROOMIFY.Roomify.service.NotificationService notificationService;

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAdminStats() {
        Map<String, Object> stats = new HashMap<>();
        List<User> users = userRepository.findAll();
        long totalUsers = users.size();
        long tenants = users.stream().filter(u -> UserRole.TENANT.equals(u.getRole())).count();
        long owners = users.stream().filter(u -> UserRole.OWNER.equals(u.getRole())).count();
        long dalalis = users.stream().filter(u -> UserRole.DALALI.equals(u.getRole())).count();
        long furnitureSellers = users.stream().filter(u -> UserRole.FURNITURE_SELLER.equals(u.getRole())).count();
        long fundis = users.stream().filter(u -> UserRole.FUNDI.equals(u.getRole())).count();
        long admins = users.stream().filter(u -> UserRole.ADMIN.equals(u.getRole()) || UserRole.SUPER_ADMIN.equals(u.getRole())).count();
        long suspendedUsers = users.stream().filter(u -> "SUSPENDED".equalsIgnoreCase(u.getStatus())).count();

        long totalProperties = roomRepository.count();
        long pendingProperties = roomRepository.findByVerificationStatus(VerificationStatus.PENDING).size();
        long verifiedProperties = roomRepository.findByVerificationStatus(VerificationStatus.VERIFIED).size();
        long rejectedProperties = roomRepository.findByVerificationStatus(VerificationStatus.REJECTED).size();
        long suspendedProperties = roomRepository.findAll().stream().filter(r -> "SUSPENDED".equalsIgnoreCase(r.getStatus())).count();
        long availableProperties = roomRepository.findAll().stream().filter(r -> "AVAILABLE".equalsIgnoreCase(r.getStatus())).count();
        long rentedProperties = roomRepository.findAll().stream().filter(r -> "RENTED".equalsIgnoreCase(r.getStatus())).count();

        long totalBookings = bookingRepository.count();

        List<Shop> shops = shopRepository.findAll();
        long totalShops = shops.size();
        long verifiedShops = shops.stream().filter(Shop::isVerified).count();
        long pendingShops = totalShops - verifiedShops;
        long totalFurniture = furnitureRepository.count();

        stats.put("totalUsers", totalUsers);
        stats.put("tenants", tenants);
        stats.put("owners", owners);
        stats.put("dalalis", dalalis);
        stats.put("furnitureSellers", furnitureSellers);
        stats.put("fundis", fundis);
        stats.put("admins", admins);
        stats.put("suspendedUsers", suspendedUsers);
        stats.put("activeUsers", totalUsers - suspendedUsers);

        stats.put("totalProperties", totalProperties);
        stats.put("pendingProperties", pendingProperties);
        stats.put("verifiedProperties", verifiedProperties);
        stats.put("rejectedProperties", rejectedProperties);
        stats.put("suspendedProperties", suspendedProperties);
        stats.put("availableProperties", availableProperties);
        stats.put("rentedProperties", rentedProperties);

        stats.put("totalBookings", totalBookings);
        stats.put("totalShops", totalShops);
        stats.put("verifiedShops", verifiedShops);
        stats.put("pendingShops", pendingShops);
        stats.put("totalFurniture", totalFurniture);

        return ResponseEntity.ok(new ApiResponse<>(true, stats, "Stats retrieved"));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<User>>> getAllUsers() {
        return ResponseEntity.ok(new ApiResponse<>(true, userRepository.findAll(), "Users retrieved"));
    }

    @GetMapping("/users/pending")
    public ResponseEntity<ApiResponse<List<User>>> getPendingUsers() {
        List<User> pendingUsers = userRepository.findByVerificationStatus(VerificationStatus.PENDING);
        return ResponseEntity.ok(new ApiResponse<>(true, pendingUsers, "Pending users retrieved"));
    }

    @PutMapping("/users/{id}/verify")
    public ResponseEntity<ApiResponse<User>> verifyUser(@PathVariable Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        user.setVerificationStatus(VerificationStatus.VERIFIED);
        user.setVerifiedAt(LocalDateTime.now());
        User saved = userRepository.save(user);
        try {
            notificationService.notifyUserAccountStatus(saved, "VERIFIED", null);
        } catch (Exception notifEx) {
            log.warn("Failed to send user verification notification for userId={}: {}", id, notifEx.getMessage());
        }
        auditService.log("VERIFY_USER", "User", id.toString(), "User verified: " + user.getEmail());

        return ResponseEntity.ok(new ApiResponse<>(true, saved, "User verified successfully"));
    }

    @PutMapping("/users/{id}/reject")
    public ResponseEntity<ApiResponse<User>> rejectUser(@PathVariable Long id, @RequestBody Map<String, String> request) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        String reason = request != null && request.containsKey("reason") ? request.get("reason") : "No reason provided";
        user.setVerificationStatus(VerificationStatus.REJECTED);
        user.setRejectionReason(reason);
        User saved = userRepository.save(user);
        try {
            notificationService.notifyUserAccountStatus(saved, "REJECTED", reason);
        } catch (Exception notifEx) {
            log.warn("Failed to send user rejection notification for userId={}: {}", id, notifEx.getMessage());
        }
        auditService.log("REJECT_USER", "User", id.toString(), "User rejected: " + user.getEmail() + ". Reason: " + reason);

        return ResponseEntity.ok(new ApiResponse<>(true, saved, "User rejected"));
    }

    @PutMapping("/users/{id}/suspend")
    public ResponseEntity<ApiResponse<User>> suspendUser(@PathVariable Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        user.setStatus("SUSPENDED");
        User saved = userRepository.save(user);
        try {
            notificationService.notifyUserAccountStatus(saved, "SUSPENDED", "Account suspended by administrator");
        } catch (Exception notifEx) {
            log.warn("Failed to send user suspension notification for userId={}: {}", id, notifEx.getMessage());
        }
        auditService.log("SUSPEND_USER", "User", id.toString(), "User suspended: " + user.getEmail());

        return ResponseEntity.ok(new ApiResponse<>(true, saved, "User suspended successfully"));
    }

    @PutMapping("/users/{id}/unsuspend")
    public ResponseEntity<ApiResponse<User>> unsuspendUser(@PathVariable Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        user.setStatus("ACTIVE");
        User saved = userRepository.save(user);
        try {
            notificationService.notifyUserAccountStatus(saved, "ACTIVE", "Account reinstated by administrator");
        } catch (Exception notifEx) {
            log.warn("Failed to send user unsuspension notification for userId={}: {}", id, notifEx.getMessage());
        }
        auditService.log("UNSUSPEND_USER", "User", id.toString(), "User unsuspended: " + user.getEmail());

        return ResponseEntity.ok(new ApiResponse<>(true, saved, "User unsuspended successfully"));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<List<AuditLog>>> getAuditLogs() {
        return ResponseEntity.ok(new ApiResponse<>(true, auditLogRepository.findAllByOrderByTimestampDesc(), "Audit logs retrieved"));
    }

    @GetMapping("/system-logs")
    public ResponseEntity<ApiResponse<List<AuditLog>>> getSystemLogs() {
        return ResponseEntity.ok(new ApiResponse<>(true, auditLogRepository.findAllByOrderByTimestampDesc(), "System logs retrieved"));
    }

    @GetMapping("/bookings")
    public ResponseEntity<ApiResponse<List<Booking>>> getAllBookings() {
        return ResponseEntity.ok(new ApiResponse<>(true, bookingRepository.findAll(), "Bookings retrieved"));
    }

    @GetMapping("/administrators")
    public ResponseEntity<ApiResponse<List<User>>> getAdministrators() {
        List<User> admins = userRepository.findAll().stream()
                .filter(u -> UserRole.ADMIN.equals(u.getRole()) || UserRole.SUPER_ADMIN.equals(u.getRole()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(new ApiResponse<>(true, admins, "Administrators retrieved"));
    }

    @PostMapping("/administrators")
    public ResponseEntity<ApiResponse<User>> createAdmin(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        if (userRepository.existsByEmail(email)) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Email already exists"));
        }

        User admin = new User();
        admin.setEmail(email);
        admin.setName(request.get("name"));
        admin.setPassword(passwordEncoder.encode(request.get("password")));
        admin.setRole(UserRole.ADMIN);
        admin.setEmailVerified(true);
        admin.setStatus("ACTIVE");
        admin.setVerificationStatus(VerificationStatus.VERIFIED);
        admin.setCreatedAt(LocalDateTime.now());
        
        User saved = userRepository.save(admin);
        auditService.log("CREATE_ADMIN", "User", saved.getId().toString(), "Admin created with email: " + email);
        
        return ResponseEntity.ok(new ApiResponse<>(true, saved, "Admin created successfully"));
    }

    @PostMapping("/admins")
    public ResponseEntity<ApiResponse<User>> createAdminLegacy(@RequestBody Map<String, String> request) {
        return createAdmin(request);
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<ApiResponse<User>> updateUserRole(@PathVariable Long id, @RequestBody Map<String, String> request) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        UserRole oldRole = user.getRole();
        UserRole newRole = UserRole.valueOf(request.get("role").toUpperCase());

        user.setRole(newRole);
        User saved = userRepository.save(user);
        auditService.log("UPDATE_ROLE", "User", id.toString(), "Role changed from " + oldRole + " to " + newRole);

        return ResponseEntity.ok(new ApiResponse<>(true, saved, "Role updated successfully"));
    }
}
