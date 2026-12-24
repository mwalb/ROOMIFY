package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.Component.JwtUtil;
import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.dto.DalaliStats;
import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.repository.RoomRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/dalali")
public class DalaliController {

    private static final Logger log = LoggerFactory.getLogger(DalaliController.class);

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private com.ROOMIFY.Roomify.repository.BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @GetMapping("/properties")
    public ResponseEntity<ApiResponse<List<Room>>> getAgentProperties(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = resolveUserId(authHeader);
            List<Room> properties = roomRepository.findByDalaliId(userId);
            return ResponseEntity.ok(new ApiResponse<>(true, properties, "Properties retrieved"));
        } catch (Exception e) {
            log.error("Failed to retrieve dalali properties: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @GetMapping("/properties/pending")
    public ResponseEntity<ApiResponse<List<Room>>> getPendingProperties(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = resolveUserId(authHeader);
            List<Room> properties = roomRepository.findPendingPropertiesByDalali(userId);
            return ResponseEntity.ok(new ApiResponse<>(true, properties, "Pending properties retrieved"));
        } catch (Exception e) {
            log.error("Failed to retrieve pending dalali properties: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @GetMapping("/properties/rented")
    public ResponseEntity<ApiResponse<List<Room>>> getRentedProperties(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = resolveUserId(authHeader);
            List<Room> properties = roomRepository.findRentedPropertiesByDalali(userId);
            return ResponseEntity.ok(new ApiResponse<>(true, properties, "Rented properties retrieved"));
        } catch (Exception e) {
            log.error("Failed to retrieve rented dalali properties: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DalaliStats>> getDalaliStats(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = resolveUserId(authHeader);
            User user = userRepository.findById(userId).orElse(null);

            DalaliStats stats = new DalaliStats();
            stats.setTotalListings(roomRepository.countByDalaliId(userId));
            stats.setActiveListings(roomRepository.countActiveByDalaliId(userId));
            stats.setPendingListings(roomRepository.countPendingByDalaliId(userId));
            stats.setRentedListings(roomRepository.countRentedByDalaliId(userId));

            Double totalFees = bookingRepository.sumFacilitationFeesByDalaliId(userId);
            if (totalFees == null || totalFees == 0) {
                totalFees = roomRepository.sumCommissionByDalaliId(userId);
            }
            stats.setTotalCommission(totalFees != null ? totalFees : 0);

            Double monthlyComm = roomRepository.sumMonthlyCommissionByDalaliId(userId);
            stats.setMonthlyCommission(monthlyComm != null ? monthlyComm : 0);

            Integer totalViews = roomRepository.sumViewsByDalaliId(userId);
            stats.setTotalViews(totalViews != null ? totalViews : 0);

            Integer totalInterested = roomRepository.sumInterestedByDalaliId(userId);
            stats.setTotalInterested(totalInterested != null ? totalInterested : 0);

            stats.setAverageRating(user != null && user.getRating() != null ? user.getRating().floatValue() : 0);

            // Convert enum to string for the response
            if (user != null && user.getVerificationStatus() != null) {
                stats.setVerificationStatus(user.getVerificationStatus().name());
            } else {
                stats.setVerificationStatus("PENDING");
            }

            return ResponseEntity.ok(new ApiResponse<>(true, stats, "Stats retrieved"));
        } catch (Exception e) {
            log.error("Failed to retrieve dalali stats: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<User>> getDalaliProfile(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long userId = resolveUserId(authHeader);
            User user = userRepository.findById(userId).orElse(null);
            if (user != null) {
                return ResponseEntity.ok(new ApiResponse<>(true, user, "Profile retrieved"));
            } else {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "User not found"));
            }
        } catch (Exception e) {
            log.error("Failed to retrieve dalali profile: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @PutMapping("/properties/{propertyId}/rented")
    public ResponseEntity<ApiResponse<Void>> markAsRented(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long propertyId) {
        try {
            Long userId = resolveUserId(authHeader);
            Room room = roomRepository.findById(propertyId).orElse(null);

            if (room == null) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Property not found"));
            }

            if (!room.getDalaliId().equals(userId)) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Unauthorized"));
            }

            room.setStatus("RENTED");
            room.setAvailable(false);
            roomRepository.save(room);

            return ResponseEntity.ok(new ApiResponse<>(true, null, "Property marked as rented"));
        } catch (Exception e) {
            log.error("Failed to mark propertyId={} as rented: {}", propertyId, e.getMessage(), e);
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    /**
     * Lists all supportive agents (Dalalis) suggested by or assigned to the authenticated Property Owner.
     */
    @GetMapping("/owner-agents")
    public ResponseEntity<ApiResponse<List<User>>> getOwnerSupportiveAgents(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Long ownerId = resolveUserId(authHeader);
            if (ownerId == null) {
                return ResponseEntity.status(org.springframework.http.HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }

            java.util.Set<Long> agentIds = new java.util.LinkedHashSet<>();
            List<Room> ownerRooms = roomRepository.findByPostedBy(ownerId);
            for (Room room : ownerRooms) {
                if (room.getDalaliId() != null && room.getDalaliId() > 0) {
                    agentIds.add(room.getDalaliId());
                }
            }

            String ownerTag = "OWNER:" + ownerId;
            for (User u : userRepository.findAll()) {
                if (com.ROOMIFY.Roomify.model.UserRole.DALALI.equals(u.getRole())) {
                    if (ownerTag.equals(u.getLocalAuthorityName())
                            || (u.getId() != null && agentIds.contains(u.getId()))) {
                        agentIds.add(u.getId());
                    }
                }
            }

            List<User> agents = agentIds.isEmpty()
                    ? java.util.Collections.emptyList()
                    : userRepository.findAllById(agentIds);
            return ResponseEntity.ok(new ApiResponse<>(true, agents, "Supportive agents retrieved"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    /**
     * Allows a Property Owner to suggest/register their supportive agent (Dalali) with a few essential details
     * (Full Name, Phone Number for login, Operating Area/Mtaa, and Login Password/PIN) and optionally link
     * the agent to the owner's properties.
     */
    @PostMapping("/owner-agents")
    public ResponseEntity<ApiResponse<User>> createOrAssignSupportiveAgent(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody java.util.Map<String, Object> payload) {
        try {
            Long ownerId = resolveUserId(authHeader);
            if (ownerId == null) {
                return ResponseEntity.status(org.springframework.http.HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            User owner = userRepository.findById(ownerId).orElse(null);
            if (owner == null || (!com.ROOMIFY.Roomify.model.UserRole.OWNER.equals(owner.getRole())
                    && !com.ROOMIFY.Roomify.model.UserRole.ADMIN.equals(owner.getRole())
                    && !com.ROOMIFY.Roomify.model.UserRole.SUPER_ADMIN.equals(owner.getRole()))) {
                return ResponseEntity.status(org.springframework.http.HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Only Property Owners can add a supportive agent"));
            }

            String name = payload.get("name") != null ? payload.get("name").toString().trim() : "";
            String phone = payload.get("phone") != null ? payload.get("phone").toString().trim() : "";
            String password = payload.get("password") != null ? payload.get("password").toString() : "";
            String locationArea = payload.get("locationArea") != null ? payload.get("locationArea").toString().trim() : "";
            boolean assignToProperties = !Boolean.FALSE.equals(payload.get("assignToMyProperties"));

            if (name.isBlank() || phone.isBlank()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, null, "Agent full name and phone number are required"));
            }
            String digits = phone.replaceAll("[^0-9]", "");
            if (digits.length() < 9) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, null, "Enter a valid phone number (at least 9 digits)"));
            }
            if (password == null || password.length() < 6) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, null, "Set a login password of at least 6 characters for your agent"));
            }

            String tail9 = digits.substring(digits.length() - 9);
            User existingByPhone = userRepository.findAll().stream()
                    .filter(u -> {
                        if (u.getPhone() == null) return false;
                        String d = u.getPhone().replaceAll("[^0-9]", "");
                        return d.equals(digits) || (d.length() >= 9 && d.substring(d.length() - 9).equals(tail9));
                    })
                    .findFirst()
                    .orElse(null);

            User agent;
            if (existingByPhone != null) {
                if (!com.ROOMIFY.Roomify.model.UserRole.DALALI.equals(existingByPhone.getRole())) {
                    return ResponseEntity.status(org.springframework.http.HttpStatus.CONFLICT)
                            .body(new ApiResponse<>(false, null, "This phone number is already used by another account role"));
                }
                agent = existingByPhone;
                agent.setName(name);
                agent.setPhone(phone);
                if (!locationArea.isBlank()) {
                    agent.setLocationArea(locationArea);
                }
                agent.setPassword(passwordEncoder.encode(password));
                if (agent.getLocalAuthorityName() == null || agent.getLocalAuthorityName().isBlank()) {
                    agent.setLocalAuthorityName("OWNER:" + ownerId);
                }
                agent = userRepository.save(agent);
            } else {
                String syntheticEmail = "agent." + digits + "@roomify.tz";
                if (userRepository.existsByEmail(syntheticEmail)) {
                    syntheticEmail = "agent." + digits + "." + System.currentTimeMillis() + "@roomify.tz";
                }
                agent = new User();
                agent.setName(name);
                agent.setPhone(phone);
                agent.setEmail(syntheticEmail);
                agent.setPassword(passwordEncoder.encode(password));
                agent.setRole(com.ROOMIFY.Roomify.model.UserRole.DALALI);
                agent.setStatus("ACTIVE");
                agent.setEmailVerified(true);
                agent.setVerificationStatus(com.ROOMIFY.Roomify.model.VerificationStatus.VERIFIED);
                agent.setBusinessName("Supportive Agent (" + owner.getName() + ")");
                agent.setLocationArea(locationArea.isBlank() ? (owner.getLocationArea() != null ? owner.getLocationArea() : "Tanzania") : locationArea);
                agent.setLocalAuthorityName("OWNER:" + ownerId);
                agent.setCreatedAt(java.time.LocalDateTime.now());
                agent.setLastLoginAt(java.time.LocalDateTime.now());
                agent = userRepository.save(agent);
            }

            if (assignToProperties && agent.getId() != null) {
                List<Room> ownerRooms = roomRepository.findByPostedBy(ownerId);
                for (Room r : ownerRooms) {
                    r.setDalaliId(agent.getId());
                    r.setDalaliName(agent.getName());
                }
                if (!ownerRooms.isEmpty()) {
                    roomRepository.saveAll(ownerRooms);
                }
            }

            return ResponseEntity.ok(new ApiResponse<>(
                    true,
                    agent,
                    "Supportive agent saved! They can now log in using phone number " + phone
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    /**
     * Unlinks a supportive agent from the authenticated owner's properties.
     */
    @DeleteMapping("/owner-agents/{agentId}")
    public ResponseEntity<ApiResponse<Void>> removeOwnerSupportiveAgent(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long agentId) {
        try {
            Long ownerId = resolveUserId(authHeader);
            if (ownerId == null) {
                return ResponseEntity.status(org.springframework.http.HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            List<Room> ownerRooms = roomRepository.findByPostedBy(ownerId);
            for (Room r : ownerRooms) {
                if (agentId.equals(r.getDalaliId())) {
                    r.setDalaliId(null);
                    r.setDalaliName(null);
                }
            }
            if (!ownerRooms.isEmpty()) {
                roomRepository.saveAll(ownerRooms);
            }
            userRepository.findById(agentId).ifPresent(u -> {
                if (("OWNER:" + ownerId).equals(u.getLocalAuthorityName())) {
                    u.setLocalAuthorityName(null);
                    userRepository.save(u);
                }
            });
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Supportive agent unlinked from your properties"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    public static String normalizeTanzanianPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Phone number is required");
        }
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.startsWith("255") && digits.length() == 12) {
            return "+" + digits;
        } else if (digits.startsWith("0") && digits.length() == 10) {
            return "+255" + digits.substring(1);
        } else if (digits.length() == 9) {
            return "+255" + digits;
        }
        if (phone.startsWith("+255") && digits.length() == 12) {
            return phone;
        }
        throw new IllegalArgumentException("Invalid Tanzanian phone number format. Expected format: 0XXXXXXXXX or +255XXXXXXXXX");
    }

    @PutMapping("/owner-agents/{agentId}/suspend")
    public ResponseEntity<ApiResponse<Void>> suspendAgentAccess(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long agentId) {
        try {
            Long ownerId = resolveUserId(authHeader);
            if (ownerId == null) {
                return ResponseEntity.status(org.springframework.http.HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            User agent = userRepository.findById(agentId).orElse(null);
            if (agent != null) {
                agent.setStatus("SUSPENDED");
                userRepository.save(agent);
            }
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Agent access suspended successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @PutMapping("/owner-agents/{agentId}/restore")
    public ResponseEntity<ApiResponse<Void>> restoreAgentAccess(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long agentId) {
        try {
            Long ownerId = resolveUserId(authHeader);
            if (ownerId == null) {
                return ResponseEntity.status(org.springframework.http.HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            User agent = userRepository.findById(agentId).orElse(null);
            if (agent != null) {
                agent.setStatus("ACTIVE");
                userRepository.save(agent);
            }
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Agent access restored successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }

    @DeleteMapping("/owner-agents/{agentId}/revoke")
    public ResponseEntity<ApiResponse<Void>> revokeAgentAccess(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long agentId) {
        try {
            Long ownerId = resolveUserId(authHeader);
            if (ownerId == null) {
                return ResponseEntity.status(org.springframework.http.HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            User agent = userRepository.findById(agentId).orElse(null);
            if (agent != null) {
                agent.setStatus("REVOKED");
                agent.setLocalAuthorityName(null);
                userRepository.save(agent);
            }
            List<Room> ownerRooms = roomRepository.findByPostedBy(ownerId);
            for (Room r : ownerRooms) {
                if (agentId.equals(r.getDalaliId())) {
                    r.setDalaliId(null);
                    r.setDalaliName(null);
                }
            }
            if (!ownerRooms.isEmpty()) {
                roomRepository.saveAll(ownerRooms);
            }
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Agent authorization permanently revoked"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, e.getMessage()));
        }
    }
    private Long resolveUserId(String authHeader) {
        try {
            // 1. Try SecurityContextHolder first
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                String principalEmail = auth.getName();
                if (principalEmail != null && !principalEmail.isBlank()) {
                    Long id = userRepository.findByEmail(principalEmail).map(User::getId).orElse(null);
                    if (id != null) return id;
                }
            }

            // 2. Fallback to extracting from the Authorization header using JwtUtil
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                String email = jwtUtil.extractEmail(token);
                if (email != null && !email.isBlank()) {
                    return userRepository.findByEmail(email).map(User::getId).orElse(null);
                }
            }
            return null;
        } catch (Exception e) {
            log.warn("Failed to resolve user ID from security context/header: {}", e.getMessage());
            return null;
        }
    }
}
