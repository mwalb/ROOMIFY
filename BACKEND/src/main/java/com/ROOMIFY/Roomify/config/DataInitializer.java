package com.ROOMIFY.Roomify.config;

import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.model.VerificationStatus;
import com.ROOMIFY.Roomify.repository.RoomRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${roomify.seed.admin.enabled:false}")
    private boolean adminSeedEnabled;

    @Value("${roomify.seed.super-admin.email:}")
    private String superAdminEmail;

    @Value("${roomify.seed.super-admin.name:Roomify Super Admin}")
    private String superAdminName;

    @Value("${roomify.seed.super-admin.password:}")
    private String superAdminPassword;

    @Value("${roomify.seed.admin.email:}")
    private String adminEmail;

    @Value("${roomify.seed.admin.name:Roomify Admin}")
    private String adminName;

    @Value("${roomify.seed.admin.password:}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        try {
            if (adminSeedEnabled) {
                log.info("Admin seeding enabled; checking configured seed accounts");
                seedAdminIfAbsent(superAdminEmail, superAdminName, superAdminPassword, UserRole.SUPER_ADMIN);
                seedAdminIfAbsent(adminEmail, adminName, adminPassword, UserRole.ADMIN);
            } else {
                log.debug("Admin seeding disabled (roomify.seed.admin.enabled=false)");
            }

            cleanupSampleRooms();
        } catch (Exception e) {
            log.error("Data initialization failed: {}", e.getMessage(), e);
        }
    }

    /**
     * Creates a privileged account only if it does not already exist and explicit
     * environment credentials were supplied. Never overwrites existing accounts.
     */
    private void seedAdminIfAbsent(String email, String name, String rawPassword, UserRole role) {
        if (email == null || email.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            log.debug("Skipping {} seed: email or password not configured", role);
            return;
        }
        String normalizedEmail = email.trim();
        if (userRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()
                || userRepository.findByEmail(normalizedEmail).isPresent()) {
            log.debug("Seed account already exists for role {}; leaving existing record untouched", role);
            return;
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setName((name != null && !name.isBlank()) ? name.trim() : role.name());
        user.setRole(role);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setCreatedAt(LocalDateTime.now());
        user.setEmailVerified(true);
        user.setStatus("ACTIVE");
        user.setVerificationStatus(VerificationStatus.VERIFIED);
        userRepository.save(user);
        log.info("Created initial {} seed account", role);
    }

    private void cleanupSampleRooms() {
        List<String> sampleTitles = Arrays.asList(
                "Cozy Studio Downtown",
                "Modern 2-Bedroom Apartment",
                "Shared Student Room",
                "Luxury Penthouse",
                "Single Room Near Campus"
        );
        List<Room> hardcodedRooms = roomRepository.findAll().stream()
                .filter(r -> r.getTitle() != null && sampleTitles.contains(r.getTitle()))
                .toList();

        if (!hardcodedRooms.isEmpty()) {
            roomRepository.deleteAll(hardcodedRooms);
            log.info("Removed {} legacy sample rooms from database", hardcodedRooms.size());
        }
    }
}
