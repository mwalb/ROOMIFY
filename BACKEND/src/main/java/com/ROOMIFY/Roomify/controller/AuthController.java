package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.Component.JwtUtil;
import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.dto.AuthResponse;
import com.ROOMIFY.Roomify.dto.GoogleRegisterRequest;
import com.ROOMIFY.Roomify.dto.RegisterRequest;
import com.ROOMIFY.Roomify.model.Shop;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.repository.ShopRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private com.ROOMIFY.Roomify.service.NotificationService notificationService;

    @Autowired
    private com.ROOMIFY.Roomify.service.SmsService smsService;

    @Autowired(required = false)
    private ShopRepository shopRepository;

    @Value("${google.client.id:}")
    private String googleClientId;

    @Value("${roomify.auth.sliding-session.enabled:false}")
    private boolean slidingSessionEnabled;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    protected static class VerifiedGoogleProfile {
        public final String email;
        public final String name;
        public final boolean emailVerified;

        public VerifiedGoogleProfile(String email, String name, boolean emailVerified) {
            this.email = email;
            this.name = name;
            this.emailVerified = emailVerified;
        }
    }

    @PostMapping("/google")
    public ResponseEntity<?> googleLogin(@RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        String idTokenString = request != null ? request.get("idToken") : null;
        if (idTokenString == null || idTokenString.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("success", false, "message", "Missing Google ID token")
            );
        }

        try {
            VerifiedGoogleProfile profile = verifyGoogleProfile(idTokenString.trim());
            if (profile == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                        Map.of("success", false, "message", "Invalid or expired Google ID token")
                );
            }

            if (profile.email == null || profile.email.isBlank() || !profile.emailVerified) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                        Map.of("success", false, "message", "Google account email is not verified")
                );
            }

            return processGoogleUser(profile.email, profile.name, httpRequest);
        } catch (Throwable e) {
            log.error("Google login failed: {}: {}", e.getClass().getSimpleName(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                    Map.of("success", false, "message", sanitizeAuthError(e, "Google login failed. Please try again."))
            );
        }
    }

    @PostMapping("/google/register")
    public ResponseEntity<?> googleRegister(@RequestBody GoogleRegisterRequest request) {
        if (request == null || request.getIdToken() == null || request.getIdToken().isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("success", false, "message", "Missing Google ID token")
            );
        }

        UserRole role;
        try {
            role = parseRegistrationRole(request.getRole());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("success", false, "message", "Choose a valid account role")
            );
        }
        if (role == UserRole.DALALI) {
            return ResponseEntity.badRequest().body(
                    Map.of("success", false, "message", "Supportive agents (Dalali) are added by Property Owners from the Owner Dashboard and log in with their phone number.")
            );
        }
        if (role != UserRole.TENANT && role != UserRole.OWNER && role != UserRole.FURNITURE_SELLER && role != UserRole.FUNDI) {
            return ResponseEntity.badRequest().body(
                    Map.of("success", false, "message", "This role cannot be registered with Google")
            );
        }
        if (!hasRequiredGoogleRegistrationDetails(request, role)) {
            return ResponseEntity.badRequest().body(
                    Map.of("success", false, "message", "Complete the required profile details for this role")
            );
        }

        try {
            VerifiedGoogleProfile profile = verifyGoogleProfile(request.getIdToken().trim());
            if (profile == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                        Map.of("success", false, "message", "Invalid or expired Google ID token")
                );
            }

            String email = profile.email;
            if (email == null || email.isBlank() || !profile.emailVerified) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                        Map.of("success", false, "message", "Google account email is not verified")
                );
            }
            if (findUserByEmail(email).isPresent()) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(
                        Map.of("success", false, "message", "Email already registered. Please login instead.")
                );
            }

            User user = new User();
            String googleName = profile.name;
            user.setName(googleName == null || googleName.isBlank() ? email.substring(0, email.indexOf('@')) : googleName);
            user.setEmail(email.trim());
            user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            user.setRole(role);
            user.setStatus("ACTIVE");
            user.setEmailVerified(true);
            user.setPhone(trimOrNull(request.getPhone()));
            user.setNidaNumber(trimOrNull(request.getNidaNumber()));
            user.setBusinessName(trimOrNull(request.getBusinessName()));
            user.setLocalAuthorityName(trimOrNull(request.getLocalAuthorityName()));
            user.setLocalAuthorityPhone(trimOrNull(request.getLocalAuthorityPhone()));
            user.setLocalAuthorityArea(trimOrNull(request.getLocalAuthorityArea()));
            user.setLocalAuthorityVillage(trimOrNull(request.getLocalAuthorityVillage()));
            user.setLocalAuthorityWard(trimOrNull(request.getLocalAuthorityWard()));
            user.setLocalAuthorityDistrict(trimOrNull(request.getLocalAuthorityDistrict()));
            user.setLocalAuthorityRegion(trimOrNull(request.getLocalAuthorityRegion()));
            user.setLicenseNumber(trimOrNull(request.getLicenseNumber()));
            user.setLocationArea(trimOrNull(request.getLocationArea()));
            user.setLatitude(request.getLatitude());
            user.setLongitude(request.getLongitude());
            user.setCreatedAt(LocalDateTime.now());
            user.setLastLoginAt(LocalDateTime.now());

            User savedUser = userRepository.saveAndFlush(user);
            ensureInitialFundiProfile(savedUser, request.getLatitude(), request.getLongitude());
            try {
                notificationService.notifyUserRegistered(savedUser);
            } catch (Throwable notifEx) {
                log.warn("Failed to send welcome notification for userId={}: {}", savedUser.getId(), notifEx.getMessage());
            }
            String jwt = jwtUtil.generateToken(savedUser.getEmail(), savedUser.getRole().name());
            return ResponseEntity.ok(buildGoogleAuthResponse(savedUser, jwt, "Google registration successful"));
        } catch (Throwable e) {
            log.error("Google registration failed: {}: {}", e.getClass().getSimpleName(), e.getMessage(), e);
            if (isUniqueEmailViolation(e)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(
                        Map.of("success", false, "message", "Email already registered. Please login instead.")
                );
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                    Map.of("success", false, "message", sanitizeAuthError(e, "Could not complete Google registration. Please verify your details and try again."))
            );
        }
    }

    private boolean isUniqueEmailViolation(Throwable e) {
        Throwable cur = e;
        while (cur != null) {
            String msg = cur.getMessage() != null ? cur.getMessage().toLowerCase(Locale.ROOT) : "";
            if (msg.contains("users_email_key") || (msg.contains("unique") && msg.contains("email")) || msg.contains("duplicate key")) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }

    private String sanitizeAuthError(Throwable e, String fallback) {
        if (isUniqueEmailViolation(e)) {
            return "Email already registered. Please login instead.";
        }
        Throwable cur = e;
        while (cur != null) {
            String msg = cur.getMessage() != null ? cur.getMessage().toLowerCase(Locale.ROOT) : "";
            if (msg.contains("users_role_check")) {
                return "Unable to register this role right now. Please contact support or try again shortly.";
            }
            if (cur instanceof DataIntegrityViolationException || cur instanceof DataAccessException
                    || msg.contains("could not execute statement") || msg.contains("sql [") || msg.contains("failing row contains")) {
                return fallback;
            }
            cur = cur.getCause();
        }
        return (e.getMessage() != null && !e.getMessage().isBlank()) ? e.getMessage() : fallback;
    }

    private UserRole parseRegistrationRole(String rawRole) {
        String normalizedRole = rawRole != null
                ? rawRole.trim().toUpperCase(Locale.ROOT)
                : "";
        return switch (normalizedRole) {
            case "SELLER" -> UserRole.FURNITURE_SELLER;
            case "FUNDI", "SERVICE_ASSISTANT", "SERVICE_PROVIDER", "FUNDI_SERVICE" -> UserRole.FUNDI;
            default -> UserRole.valueOf(normalizedRole);
        };
    }

    private void ensureInitialFundiProfile(User savedUser, Double lat, Double lng) {
        if (savedUser == null || savedUser.getRole() != UserRole.FUNDI || shopRepository == null || savedUser.getId() == null) {
            return;
        }
        try {
            if (!shopRepository.findByOwnerId(savedUser.getId()).isEmpty()) {
                return;
            }
            Shop fundiProfile = new Shop();
            String displayName = hasText(savedUser.getBusinessName()) ? savedUser.getBusinessName().trim() : savedUser.getName();
            fundiProfile.setName(displayName);
            fundiProfile.setOwnerId(savedUser.getId());
            fundiProfile.setSellerCategory(displayName.toLowerCase(Locale.ROOT).contains("fundi")
                    ? displayName
                    : "Fundi / Service");
            fundiProfile.setDescription("Official Roomify Fundi & Service Assistant profile for " + displayName + ".");
            fundiProfile.setAddress(hasText(savedUser.getLocationArea()) ? savedUser.getLocationArea().trim() : "Dar es Salaam");
            fundiProfile.setContactPhone(savedUser.getPhone());
            fundiProfile.setWhatsappPhone(savedUser.getPhone());
            fundiProfile.setContactEmail(savedUser.getEmail());
            fundiProfile.setLatitude(lat != null ? lat : 0.0);
            fundiProfile.setLongitude(lng != null ? lng : 0.0);
            fundiProfile.setVerified(false);
            fundiProfile.setSellerPlan("FREE_TIER");
            fundiProfile.setDeliveryAvailable(true);
            fundiProfile.setStorePickup(false);
            fundiProfile.setCreatedAt(LocalDateTime.now());
            fundiProfile.setUpdatedAt(LocalDateTime.now());
            shopRepository.save(fundiProfile);
        } catch (Throwable ex) {
            log.warn("Could not auto-create initial Fundi profile for userId={}: {}", savedUser.getId(), ex.getMessage());
        }
    }

    private boolean hasRequiredGoogleRegistrationDetails(GoogleRegisterRequest request, UserRole role) {
        if (!hasText(request.getPhone())) {
            return false;
        }
        if (role == UserRole.TENANT) {
            return true;
        }
        if (role == UserRole.FURNITURE_SELLER || role == UserRole.FUNDI) {
            return hasText(request.getBusinessName());
        }
        boolean hasCommonDetails = hasText(request.getBusinessName())
                && hasText(request.getNidaNumber())
                && hasText(request.getLocalAuthorityName())
                && hasText(request.getLocalAuthorityPhone())
                && hasText(request.getLocalAuthorityArea())
                && hasText(request.getLocalAuthorityVillage());
        return hasCommonDetails && (role != UserRole.DALALI || hasText(request.getLocationArea()));
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    protected VerifiedGoogleProfile verifyGoogleProfile(String idTokenString) {
        List<String> validAudiences = new ArrayList<>();
        if (googleClientId != null && !googleClientId.isBlank()) {
            for (String id : googleClientId.split(",")) {
                if (!id.trim().isEmpty()) {
                    validAudiences.add(id.trim());
                }
            }
        }

        // Strategy 1: Local cryptographic verification via GoogleIdTokenVerifier + GsonFactory
        try {
            GoogleIdTokenVerifier.Builder builder = new GoogleIdTokenVerifier.Builder(
                    GoogleNetHttpTransport.newTrustedTransport(),
                    GsonFactory.getDefaultInstance()
            );
            if (!validAudiences.isEmpty()) {
                builder.setAudience(validAudiences);
            }
            GoogleIdToken token = builder.build().verify(idTokenString);
            if (token == null) {
                token = new GoogleIdTokenVerifier.Builder(
                        GoogleNetHttpTransport.newTrustedTransport(),
                        GsonFactory.getDefaultInstance()
                ).build().verify(idTokenString);
            }
            if (token != null) {
                GoogleIdToken.Payload payload = token.getPayload();
                return new VerifiedGoogleProfile(
                        payload.getEmail(),
                        (String) payload.get("name"),
                        Boolean.TRUE.equals(payload.getEmailVerified())
                );
            }
        } catch (Throwable verifierErr) {
            log.warn("GoogleIdTokenVerifier warning (falling back to Google tokeninfo endpoint): {}",
                    verifierErr.getClass().getSimpleName());
        }

        // Strategy 2: Official Google OAuth2 tokeninfo verification endpoint
        try {
            String url = "https://oauth2.googleapis.com/tokeninfo?id_token="
                    + URLEncoder.encode(idTokenString, StandardCharsets.UTF_8);
            ResponseEntity<String> resp = restTemplate.getForEntity(URI.create(url), String.class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                JsonNode node = objectMapper.readTree(resp.getBody());
                String email = node.path("email").asText(null);
                String name = node.path("name").asText(null);
                String emailVerifiedStr = node.path("email_verified").asText("false");
                boolean emailVerified = "true".equalsIgnoreCase(emailVerifiedStr) || node.path("email_verified").asBoolean(false);
                String iss = node.path("iss").asText("");
                if (email != null && !email.isBlank()
                        && (iss.contains("accounts.google.com") || iss.isEmpty())) {
                    return new VerifiedGoogleProfile(email, name, emailVerified);
                }
            }
        } catch (Throwable tokenInfoErr) {
            log.warn("Google tokeninfo endpoint error: {}", tokenInfoErr.getMessage());
        }

        return null;
    }

    private ResponseEntity<?> processGoogleUser(String email, String name, HttpServletRequest httpRequest) {
        User user = findUserByEmail(email).orElse(null);
        if (user == null) {
            // Do NOT auto-assign TENANT for new Google users; require explicit role selection (TENANT, OWNER, FURNITURE_SELLER, or FUNDI).
            Map<String, Object> rolePrompt = new HashMap<>();
            rolePrompt.put("success", false);
            rolePrompt.put("requiresRoleSelection", true);
            rolePrompt.put("email", email.trim());
            rolePrompt.put("name", (name != null && !name.isBlank()) ? name.trim() : email.substring(0, email.indexOf('@')));
            rolePrompt.put("message", "Please choose your exact Roomify role (Tenant, Property Owner, Furniture Seller, or Fundi / Service Assistant) to complete sign-up.");
            log.info("Google sign-in requires role selection for new email={}", email.trim());
            return ResponseEntity.ok(rolePrompt);
        }
        if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                    Map.of("success", false, "message", "This account has been suspended")
            );
        }

        if (name != null && !name.isBlank() && (user.getName() == null || user.getName().isBlank())) {
            user.setName(name.trim());
        }
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        }
        if (user.getStatus() == null || user.getStatus().isBlank()) {
            user.setStatus("ACTIVE");
        }
        user.setEmailVerified(true);

        UserRole effectiveRole = user.getRole() != null ? user.getRole() : UserRole.TENANT;
        user.setRole(effectiveRole);
        user.setLastLoginAt(LocalDateTime.now());
        user = userRepository.saveAndFlush(user);

        // Existing user signed in: send login notification
        try {
            String clientIp = extractClientIp(httpRequest);
            String userAgent = httpRequest != null ? httpRequest.getHeader("User-Agent") : "Google Sign-In";
            notificationService.notifyUserLogin(user, clientIp, userAgent);
        } catch (Throwable notifEx) {
            log.warn("Failed to dispatch Google login notification for userId={}: {}", user.getId(), notifEx.getMessage());
        }

        String jwt = jwtUtil.generateToken(user.getEmail(), effectiveRole.name());
        log.info("Google login successful for userId={}", user.getId());
        return ResponseEntity.ok(buildGoogleAuthResponse(user, jwt, "Google login successful"));
    }

    private Map<String, Object> buildGoogleAuthResponse(User user, String jwt, String message) {
        UserRole effectiveRole = user.getRole() != null ? user.getRole() : UserRole.TENANT;
        Map<String, Object> userData = new HashMap<>();
        userData.put("id", user.getId());
        userData.put("email", user.getEmail());
        userData.put("name", user.getName() != null ? user.getName() : "");
        userData.put("role", effectiveRole.name().toLowerCase());
        userData.put("emailVerified", user.isEmailVerified());
        userData.put("status", user.getStatus() != null ? user.getStatus() : "ACTIVE");
        userData.put("profileImage", user.getProfileImage());
        userData.put("phone", user.getPhone());
        userData.put("bio", user.getBio());
        userData.put("businessName", user.getBusinessName());
        userData.put("locationArea", user.getLocationArea());
        if (user.getVerificationStatus() != null) {
            userData.put("verificationStatus", user.getVerificationStatus().name());
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("requiresRoleSelection", false);
        resp.put("message", message);
        resp.put("token", jwt);
        resp.put("expiresAt", jwtUtil.extractExpirationMillis(jwt));
        resp.put("sessionDurationMs", jwtUtil.getExpirationMillis());
        resp.put("user", userData);
        return resp;
    }


    @PostMapping("/api/auth/save-fcm-token")
    public ResponseEntity<ApiResponse<Void>> saveFcmToken(
            @RequestParam Long userId,
            @RequestParam String fcmToken) {
        try {
            User user = userRepository.findById(userId).orElse(null);
            if (user != null) {
                user.setFcmToken(fcmToken);
                userRepository.save(user);
                log.debug("FCM token updated for userId={}", userId);
                return ResponseEntity.ok(new ApiResponse<>(true, null, "FCM token saved"));
            }
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "User not found"));
        } catch (Exception e) {
            log.error("Error saving FCM token for userId={}: {}", userId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error saving token: " + e.getMessage()));
        }
    }


    @PostMapping("/register")
    public ResponseEntity<AuthResponse> registerUser(@RequestBody RegisterRequest request) {
        try {
            if (userService.existsByEmail(request.getEmail())) {
                return ResponseEntity
                        .status(HttpStatus.CONFLICT)
                        .body(new AuthResponse(false, null, null, "Email already registered"));
            }

            User user = new User();
            user.setName(request.getName());
            user.setEmail(request.getEmail());
            user.setPassword(passwordEncoder.encode(request.getPassword()));

            UserRole userRole = parseRegistrationRole(request.getRole());
            if (userRole == UserRole.DALALI) {
                return ResponseEntity
                        .status(HttpStatus.BAD_REQUEST)
                        .body(new AuthResponse(false, null, null,
                                "Supportive agents (Dalali) cannot self-register. A Property Owner can add their supportive agent from the Owner Dashboard."));
            }
            if (userRole != UserRole.TENANT && userRole != UserRole.OWNER && userRole != UserRole.FURNITURE_SELLER && userRole != UserRole.FUNDI) {
                return ResponseEntity
                        .status(HttpStatus.FORBIDDEN)
                        .body(new AuthResponse(false, null, null, "This role cannot self-register."));
            }
            user.setRole(userRole);
            user.setStatus("ACTIVE");

            user.setPhone(request.getPhone());
            user.setNidaNumber(request.getNidaNumber());

            if (userRole == UserRole.OWNER) {
                if (request.getBusinessName() != null && !request.getBusinessName().isEmpty()) {
                    user.setBusinessName(request.getBusinessName());
                }
                user.setLocalAuthorityName(request.getLocalAuthorityName() != null ? request.getLocalAuthorityName() : request.getBaloziName());
                user.setLocalAuthorityPhone(request.getLocalAuthorityPhone() != null ? request.getLocalAuthorityPhone() : request.getBaloziPhone());
                user.setLocalAuthorityArea(request.getLocalAuthorityArea() != null ? request.getLocalAuthorityArea() : request.getBaloziArea());
                user.setLocalAuthorityVillage(request.getLocalAuthorityVillage() != null ? request.getLocalAuthorityVillage() : request.getBaloziVillage());
                user.setLocalAuthorityWard(request.getLocalAuthorityWard() != null ? request.getLocalAuthorityWard() : request.getBaloziWard());
                user.setLocalAuthorityDistrict(request.getLocalAuthorityDistrict() != null ? request.getLocalAuthorityDistrict() : request.getBaloziDistrict());
                user.setLocalAuthorityRegion(request.getLocalAuthorityRegion() != null ? request.getLocalAuthorityRegion() : request.getBaloziRegion());
            } else if (userRole == UserRole.FURNITURE_SELLER || userRole == UserRole.FUNDI) {
                if (request.getBusinessName() != null && !request.getBusinessName().isBlank()) {
                    user.setBusinessName(request.getBusinessName().trim());
                }
                if (request.getLocationArea() != null && !request.getLocationArea().isBlank()) {
                    user.setLocationArea(request.getLocationArea().trim());
                }
            }

            user.setEmailVerified(false);
            user.setLatitude(request.getLatitude());
            user.setLongitude(request.getLongitude());

            // Use LocalDateTime.now() instead of System.currentTimeMillis()
            user.setCreatedAt(LocalDateTime.now());
            user.setLastLoginAt(LocalDateTime.now());

            User savedUser = userService.save(user);
            ensureInitialFundiProfile(savedUser, request.getLatitude(), request.getLongitude());
            try {
                notificationService.notifyUserRegistered(savedUser);
            } catch (Exception notifEx) {
                log.warn("Failed to send welcome notification for userId={}: {}", savedUser.getId(), notifEx.getMessage());
            }

            String token = jwtUtil.generateToken(savedUser.getEmail(), savedUser.getRole().name());

            AuthResponse response = new AuthResponse(
                    true,
                    token,
                    savedUser,
                    "Registration successful",
                    jwtUtil.extractExpirationMillis(token),
                    jwtUtil.getExpirationMillis()
            );

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Registration failed: {}", e.getMessage(), e);
            HttpStatus status = isUniqueEmailViolation(e) ? HttpStatus.CONFLICT : HttpStatus.INTERNAL_SERVER_ERROR;
            return ResponseEntity
                    .status(status)
                    .body(new AuthResponse(false, null, null, sanitizeAuthError(e, "Registration failed. Please check your details and try again.")));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody Map<String, String> request,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();

        try {
            String identifier = request.get("email");
            if (identifier == null || identifier.isBlank()) {
                identifier = request.getOrDefault("phone", request.get("identifier"));
            }
            String password = request.get("password");
            String role = request.get("role");

            // Find user by email OR phone number (supports supportive agents logging in via phone)
            Optional<User> userOptional = findUserByEmailOrPhone(identifier);

            if (userOptional.isEmpty()) {
                response.put("success", false);
                response.put("message", "No account found with this email or phone number");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            User user = userOptional.get();

            if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
                response.put("success", false);
                response.put("message", "Your account has been suspended by an Administrator.");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            // Verify password
            if (user.getPassword() == null || !passwordEncoder.matches(password, user.getPassword())) {
                response.put("success", false);
                response.put("message", "Invalid password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Update last login
            user.setLastLoginAt(LocalDateTime.now());
            User updatedUser = userRepository.save(user);

            // Dispatch login notification & alert email
            try {
                String clientIp = extractClientIp(httpRequest);
                String userAgent = httpRequest != null ? httpRequest.getHeader("User-Agent") : "Web/Mobile App";
                notificationService.notifyUserLogin(updatedUser, clientIp, userAgent);
            } catch (Exception ex) {
                log.warn("Failed to dispatch login notification for userId={}: {}", updatedUser.getId(), ex.getMessage());
            }

            // Generate token with role
            String token = jwtUtil.generateToken(updatedUser.getEmail(), updatedUser.getRole().name());

            // Prepare response
            Map<String, Object> userData = new HashMap<>();
            userData.put("id", updatedUser.getId());
            userData.put("email", updatedUser.getEmail());
            userData.put("name", updatedUser.getName());
            userData.put("role", updatedUser.getRole().toString().toLowerCase());
            userData.put("emailVerified", updatedUser.isEmailVerified());
            userData.put("status", updatedUser.getStatus());
            userData.put("profileImage", updatedUser.getProfileImage());
            userData.put("phone", updatedUser.getPhone());
            userData.put("bio", updatedUser.getBio());
            userData.put("businessName", updatedUser.getBusinessName());
            userData.put("locationArea", updatedUser.getLocationArea());
            if (updatedUser.getVerificationStatus() != null) {
                userData.put("verificationStatus", updatedUser.getVerificationStatus().name());
            }

            response.put("success", true);
            response.put("message", "Login successful");
            response.put("token", token);
            response.put("expiresAt", jwtUtil.extractExpirationMillis(token));
            response.put("sessionDurationMs", jwtUtil.getExpirationMillis());
            response.put("user", userData);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Login failed: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "Login failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/test-token")
    public ResponseEntity<Map<String, Object>> testToken(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        Map<String, Object> response = new HashMap<>();

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.put("success", false);
            response.put("message", "No token provided");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        try {
            String token = authHeader.substring(7);
            String email = jwtUtil.extractEmail(token);
            boolean isValid = jwtUtil.validateToken(token);

            response.put("success", true);
            response.put("email", email);
            response.put("isValid", isValid);
            response.put("tokenPreview", token.substring(0, Math.min(50, token.length())) + "...");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> getCurrentUser(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new AuthResponse(false, null, null, "No token provided"));
            }

            String token = authHeader.substring(7).trim();
            if (token.isEmpty() || !jwtUtil.validateToken(token)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new AuthResponse(false, null, null, "Session expired or invalid token"));
            }

            String email = jwtUtil.extractEmail(token);
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new AuthResponse(false, null, null, "User not found"));
            }

            if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new AuthResponse(false, null, null, "Your account has been suspended by an Administrator."));
            }

            String effectiveToken = token;
            long sessionDurationMs = jwtUtil.getExpirationMillis();
            if (slidingSessionEnabled) {
                long remaining = jwtUtil.extractRemainingMillis(token);
                if (remaining < (sessionDurationMs / 4)) {
                    String role = user.getRole() != null ? user.getRole().name() : UserRole.TENANT.name();
                    effectiveToken = jwtUtil.generateToken(user.getEmail(), role);
                }
            }

            Long expiresAt = jwtUtil.extractExpirationMillis(effectiveToken);
            return ResponseEntity.ok(new AuthResponse(true, effectiveToken, user, "Session restored", expiresAt, sessionDurationMs));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new AuthResponse(false, null, null, "Session expired or invalid token"));
        }
    }

    @PostMapping("/guest")
    public ResponseEntity<Map<String, Object>> guestLogin() {
        Map<String, Object> response = new HashMap<>();

        try {
            // Create a temporary guest user or return a guest token
            String guestToken = jwtUtil.generateToken("guest@temp.com", "GUEST");

            Map<String, Object> userData = new HashMap<>();
            userData.put("id", -1);
            userData.put("email", "guest@temp.com");
            userData.put("name", "Guest User");
            userData.put("role", "guest");
            userData.put("emailVerified", false);

            response.put("success", true);
            response.put("message", "Guest login successful");
            response.put("token", guestToken);
            response.put("expiresAt", jwtUtil.extractExpirationMillis(guestToken));
            response.put("sessionDurationMs", jwtUtil.getExpirationMillis());
            response.put("user", userData);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Guest login failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Logged out successfully");
        return ResponseEntity.ok(response);
    }

    private static final int RESET_CODE_TTL_MINUTES = 15;
    private static final int RESET_RESEND_COOLDOWN_SECONDS = 60;
    private static final int RESET_MAX_ATTEMPTS = 5;
    private static final int PHONE_OTP_TTL_MINUTES = 10;
    private static final int PHONE_OTP_RESEND_COOLDOWN_SECONDS = 60;
    private static final int PHONE_OTP_MAX_ATTEMPTS = 5;
    private final java.security.SecureRandom secureRandom = new java.security.SecureRandom();

    private Optional<User> findUserByPhoneStrict(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            return Optional.empty();
        }
        String trimmed = rawPhone.trim();
        String digits = trimmed.replaceAll("[^0-9]", "");
        if (digits.length() < 9) {
            return Optional.empty();
        }

        try {
            Optional<User> exact = userRepository.findByPhone(trimmed);
            if (exact.isPresent()) {
                return exact;
            }
            String normalized = smsService.normalizePhone(trimmed);
            if (!normalized.isBlank() && !normalized.equals(trimmed)) {
                Optional<User> byNormalized = userRepository.findByPhone(normalized);
                if (byNormalized.isPresent()) {
                    return byNormalized;
                }
            }
        } catch (RuntimeException dupEx) {
            log.debug("Non-unique phone lookup for {}; falling back to prioritized scan", com.ROOMIFY.Roomify.service.SmsService.maskPhone(trimmed));
        }

        String tail9 = digits.substring(digits.length() - 9);
        return userRepository.findAll().stream()
                .filter(u -> {
                    if (u.getPhone() == null || u.getPhone().isBlank()) return false;
                    String uDigits = u.getPhone().replaceAll("[^0-9]", "");
                    return uDigits.equals(digits)
                            || (uDigits.length() >= 9 && uDigits.substring(uDigits.length() - 9).equals(tail9));
                })
                .sorted((a, b) -> {
                    boolean aActive = !"SUSPENDED".equalsIgnoreCase(a.getStatus());
                    boolean bActive = !"SUSPENDED".equalsIgnoreCase(b.getStatus());
                    if (aActive != bActive) {
                        return Boolean.compare(bActive, aActive);
                    }
                    boolean aDalali = UserRole.DALALI.equals(a.getRole());
                    boolean bDalali = UserRole.DALALI.equals(b.getRole());
                    return Boolean.compare(bDalali, aDalali);
                })
                .findFirst();
    }

    @PostMapping("/phone/request-otp")
    public ResponseEntity<ApiResponse<Map<String, String>>> requestPhoneLoginOtp(@RequestBody Map<String, String> request) {
        try {
            String rawPhone = request != null ? request.get("phone") : null;
            String digits = rawPhone != null ? rawPhone.replaceAll("[^0-9]", "") : "";
            if (digits.length() < 9) {
                return ResponseEntity.badRequest().body(
                        new ApiResponse<>(false, null, "Enter a valid phone number (e.g. 0712345678 or +255712345678)")
                );
            }

            Optional<User> userOpt = findUserByPhoneStrict(rawPhone);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                        new ApiResponse<>(false, null, "No account is registered with this phone number.")
                );
            }

            User user = userOpt.get();
            if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                        new ApiResponse<>(false, null, "Your account has been suspended by an Administrator.")
                );
            }

            LocalDateTime now = LocalDateTime.now();
            if (user.getPhoneOtpExpiry() != null) {
                LocalDateTime issuedAt = user.getPhoneOtpExpiry().minusMinutes(PHONE_OTP_TTL_MINUTES);
                if (issuedAt.plusSeconds(PHONE_OTP_RESEND_COOLDOWN_SECONDS).isAfter(now)) {
                    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(
                            new ApiResponse<>(false, null, "Please wait a minute before requesting another code.")
                    );
                }
            }

            String otpCode = String.format("%06d", secureRandom.nextInt(1_000_000));
            user.setPhoneOtpHash(passwordEncoder.encode(otpCode));
            user.setPhoneOtpExpiry(now.plusMinutes(PHONE_OTP_TTL_MINUTES));
            user.setPhoneOtpAttempts(0);
            userRepository.save(user);

            com.ROOMIFY.Roomify.service.NotificationService.OtpDeliveryResult delivery =
                    notificationService.sendPhoneLoginOtp(user, otpCode);
            if (!delivery.hasAnyDelivery()) {
                user.setPhoneOtpHash(null);
                user.setPhoneOtpExpiry(null);
                user.setPhoneOtpAttempts(0);
                userRepository.save(user);
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(
                        new ApiResponse<>(
                                false,
                                null,
                                "SMS gateway is not configured yet and this account has no reachable email/push device. Please sign in with your Phone + Password, or configure SMS_GATEWAY_URL."
                        )
                );
            }

            String channels = delivery.channelSummary();
            String maskedPhone = com.ROOMIFY.Roomify.service.SmsService.maskPhone(user.getPhone());
            log.info("Phone OTP login code issued for userId={} via {}", user.getId(), channels);

            Map<String, String> payload = new LinkedHashMap<>();
            payload.put("maskedPhone", maskedPhone);
            payload.put("channels", channels);
            return ResponseEntity.ok(new ApiResponse<>(true, payload, "Login code sent via " + channels + "."));
        } catch (Exception e) {
            log.error("Phone OTP request failed: {}: {}", e.getClass().getSimpleName(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                    new ApiResponse<>(false, null, sanitizeAuthError(e, "Could not send login code. Please ensure the backend database migration (V7) is applied and try again."))
            );
        }
    }

    @PostMapping("/phone/verify-otp")
    public ResponseEntity<Map<String, Object>> verifyPhoneLoginOtp(
            @RequestBody Map<String, String> request,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();

        try {
            String rawPhone = request != null ? request.get("phone") : null;
            String code = request != null ? request.get("code") : null;
            if (rawPhone == null || rawPhone.isBlank() || code == null || code.isBlank()) {
                response.put("success", false);
                response.put("message", "Phone number and 6-digit code are required.");
                return ResponseEntity.badRequest().body(response);
            }

            Optional<User> userOpt = findUserByPhoneStrict(rawPhone);
            if (userOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "Invalid phone number or verification code.");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            User user = userOpt.get();
            if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
                response.put("success", false);
                response.put("message", "Your account has been suspended by an Administrator.");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            LocalDateTime now = LocalDateTime.now();
            if (user.getPhoneOtpHash() == null || user.getPhoneOtpExpiry() == null
                    || user.getPhoneOtpExpiry().isBefore(now)) {
                response.put("success", false);
                response.put("message", "Invalid or expired verification code.");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            int attempts = user.getPhoneOtpAttempts() == null ? 0 : user.getPhoneOtpAttempts();
            if (attempts >= PHONE_OTP_MAX_ATTEMPTS) {
                user.setPhoneOtpHash(null);
                user.setPhoneOtpExpiry(null);
                userRepository.save(user);
                response.put("success", false);
                response.put("message", "Too many wrong attempts. Please request a new code.");
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(response);
            }

            if (!passwordEncoder.matches(code.trim(), user.getPhoneOtpHash())) {
                user.setPhoneOtpAttempts(attempts + 1);
                userRepository.save(user);
                response.put("success", false);
                response.put("message", "Invalid or expired verification code.");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            user.setPhoneOtpHash(null);
            user.setPhoneOtpExpiry(null);
            user.setPhoneOtpAttempts(0);
            user.setLastLoginAt(now);
            User updatedUser = userRepository.save(user);

            try {
                String clientIp = extractClientIp(httpRequest);
                String userAgent = httpRequest != null ? httpRequest.getHeader("User-Agent") : "Phone OTP Sign-In";
                notificationService.notifyUserLogin(updatedUser, clientIp, userAgent);
            } catch (Exception ex) {
                log.warn("Failed to dispatch phone OTP login notification for userId={}: {}", updatedUser.getId(), ex.getMessage());
            }

            UserRole effectiveRole = updatedUser.getRole() != null ? updatedUser.getRole() : UserRole.TENANT;
            String token = jwtUtil.generateToken(updatedUser.getEmail(), effectiveRole.name());

            Map<String, Object> userData = new HashMap<>();
            userData.put("id", updatedUser.getId());
            userData.put("email", updatedUser.getEmail());
            userData.put("name", updatedUser.getName());
            userData.put("role", effectiveRole.name().toLowerCase());
            userData.put("emailVerified", updatedUser.isEmailVerified());
            userData.put("status", updatedUser.getStatus());
            userData.put("profileImage", updatedUser.getProfileImage());
            userData.put("phone", updatedUser.getPhone());
            userData.put("bio", updatedUser.getBio());
            userData.put("businessName", updatedUser.getBusinessName());
            userData.put("locationArea", updatedUser.getLocationArea());
            if (updatedUser.getVerificationStatus() != null) {
                userData.put("verificationStatus", updatedUser.getVerificationStatus().name());
            }

            response.put("success", true);
            response.put("message", "Login successful");
            response.put("token", token);
            response.put("expiresAt", jwtUtil.extractExpirationMillis(token));
            response.put("sessionDurationMs", jwtUtil.getExpirationMillis());
            response.put("user", userData);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Phone OTP verify failed: {}: {}", e.getClass().getSimpleName(), e.getMessage(), e);
            response.put("success", false);
            response.put("message", sanitizeAuthError(e, "Verification failed. Please try again."));
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    private Optional<User> findUserByEmail(String email) {
        if (email == null || email.isBlank()) return Optional.empty();
        String trimmed = email.trim();
        try {
            Optional<User> exact = userRepository.findByEmailIgnoreCase(trimmed);
            if (exact.isPresent()) {
                return exact;
            }
            return userRepository.findByEmail(trimmed);
        } catch (RuntimeException dupEx) {
            return userRepository.findAll().stream()
                    .filter(u -> u.getEmail() != null && u.getEmail().trim().equalsIgnoreCase(trimmed))
                    .findFirst();
        }
    }

    /**
     * Resolves a user by either email address or Tanzanian/international phone number.
     * Supports formats like 0712345678, +255712345678, 255712345678 by matching the trailing 9 digits.
     */
    private Optional<User> findUserByEmailOrPhone(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }
        String trimmed = identifier.trim();
        if (trimmed.contains("@")) {
            return findUserByEmail(trimmed);
        }

        // First try exact phone lookup or email fallback
        try {
            Optional<User> byExactPhone = userRepository.findByPhone(trimmed);
            if (byExactPhone.isPresent()) {
                return byExactPhone;
            }
        } catch (RuntimeException dupEx) {
            log.debug("Non-unique phone lookup in findUserByEmailOrPhone; falling back to stream");
        }
        Optional<User> byEmail = findUserByEmail(trimmed);
        if (byEmail.isPresent()) {
            return byEmail;
        }

        String digits = trimmed.replaceAll("[^0-9]", "");
        if (digits.length() >= 9) {
            String tail9 = digits.substring(digits.length() - 9);
            return userRepository.findAll().stream()
                    .filter(u -> {
                        if (u.getPhone() == null || u.getPhone().isBlank()) return false;
                        String uDigits = u.getPhone().replaceAll("[^0-9]", "");
                        return uDigits.equals(digits)
                                || (uDigits.length() >= 9 && uDigits.substring(uDigits.length() - 9).equals(tail9));
                    })
                    // Prefer DALALI / active accounts if multiple accounts share a phone number
                    .sorted((a, b) -> {
                        boolean aDalali = UserRole.DALALI.equals(a.getRole());
                        boolean bDalali = UserRole.DALALI.equals(b.getRole());
                        return Boolean.compare(bDalali, aDalali);
                    })
                    .findFirst();
        }
        return Optional.empty();
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) return email;
        return email.charAt(0) + "***" + email.substring(at - 1);
    }

    /**
     * Step 1: generate a one-time code and email it ONLY to the address registered for that account.
     * The code is stored hashed and is never returned in the API response.
     */
    @PostMapping("/forgot-password")
    @Transactional
    public ResponseEntity<ApiResponse<String>> forgotPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Email is required"));
        }
        String genericMessage = "If an account exists for " + maskEmail(email.trim())
                + ", a 6-digit reset code has been sent. Check your inbox and spam folder.";

        Optional<User> userOpt = findUserByEmail(email);
        if (userOpt.isEmpty()) {
            // Same response as success so account existence is not revealed.
            return ResponseEntity.ok(new ApiResponse<>(true, null, genericMessage));
        }

        User user = userOpt.get();
        LocalDateTime now = LocalDateTime.now();
        if (user.getResetTokenExpiry() != null) {
            LocalDateTime issuedAt = user.getResetTokenExpiry().minusMinutes(RESET_CODE_TTL_MINUTES);
            if (issuedAt.plusSeconds(RESET_RESEND_COOLDOWN_SECONDS).isAfter(now)) {
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(new ApiResponse<>(
                        false, null, "Please wait a minute before requesting another code"));
            }
        }

        String resetCode = String.format("%06d", secureRandom.nextInt(1_000_000));
        user.setPasswordResetToken(passwordEncoder.encode(resetCode));
        user.setResetTokenExpiry(now.plusMinutes(RESET_CODE_TTL_MINUTES));
        user.setResetAttempts(0);
        userRepository.save(user);

        // Always sent to the stored email of this user (never to a client-supplied address).
        log.info("Password reset code issued for userId={}", user.getId());
        try {
            notificationService.sendPasswordResetCode(user, resetCode);
        } catch (Exception notifEx) {
            log.warn("Failed to send password reset email for userId={}: {}", user.getId(), notifEx.getMessage());
        }
        return ResponseEntity.ok(new ApiResponse<>(true, null, genericMessage));
    }

    /**
     * Step 2: verify the emailed code and set the new password.
     */
    @PostMapping("/reset-password")
    @Transactional
    public ResponseEntity<ApiResponse<String>> resetPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String code = request.get("code");
        String newPassword = request.get("newPassword");
        if (email == null || email.isBlank() || code == null || code.isBlank()
                || newPassword == null || newPassword.isBlank()) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null,
                    "Email, reset code and new password are required"));
        }
        if (newPassword.length() < 6) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null,
                    "Password must be at least 6 characters"));
        }

        String invalid = "Invalid or expired reset code";
        Optional<User> userOpt = findUserByEmail(email);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiResponse<>(false, null, invalid));
        }
        User user = userOpt.get();

        if (user.getPasswordResetToken() == null || user.getResetTokenExpiry() == null
                || user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiResponse<>(false, null, invalid));
        }
        int attempts = user.getResetAttempts() == null ? 0 : user.getResetAttempts();
        if (attempts >= RESET_MAX_ATTEMPTS) {
            user.setPasswordResetToken(null);
            user.setResetTokenExpiry(null);
            userRepository.save(user);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(new ApiResponse<>(false, null,
                    "Too many wrong attempts. Please request a new code"));
        }
        if (!passwordEncoder.matches(code.trim(), user.getPasswordResetToken())) {
            user.setResetAttempts(attempts + 1);
            userRepository.save(user);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiResponse<>(false, null, invalid));
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordResetToken(null);
        user.setResetTokenExpiry(null);
        user.setResetAttempts(0);
        userRepository.save(user);
        return ResponseEntity.ok(new ApiResponse<>(true, "Success", "Password reset successfully. You can now login."));
    }

    private String extractClientIp(HttpServletRequest request) {
        if (request == null) return "Unknown";
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            return xf.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}