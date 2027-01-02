package com.ROOMIFY.Roomify.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    @Value("${firebase.credentials.json:}")
    private String firebaseCredentialsJson;

    @Value("${firebase.credentials.base64:}")
    private String firebaseCredentialsBase64;

    @Value("${firebase.credentials.path:}")
    private String firebaseCredentialsPath;

    @PostConstruct
    public void init() {
        if (!FirebaseApp.getApps().isEmpty()) {
            return;
        }

        try (InputStream credentialsStream = resolveCredentialsStream()) {
            if (credentialsStream == null) {
                log.warn("Firebase credentials not configured (FIREBASE_CREDENTIALS_JSON / FIREBASE_CREDENTIALS_BASE64 / FIREBASE_CREDENTIALS_PATH). Push notifications disabled.");
                return;
            }

            GoogleCredentials credentials = GoogleCredentials.fromStream(credentialsStream);
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(credentials)
                    .build();

            FirebaseApp app = FirebaseApp.initializeApp(options);
            log.info("Firebase Admin SDK initialized successfully (app={}, projectId={})",
                    app.getName(), app.getOptions().getProjectId());
        } catch (IOException | IllegalArgumentException e) {
            log.error("Failed to initialize Firebase Admin SDK: {}", e.getMessage(), e);
        }
    }

    private InputStream resolveCredentialsStream() throws IOException {
        if (firebaseCredentialsBase64 != null && !firebaseCredentialsBase64.isBlank()) {
            byte[] decoded = Base64.getMimeDecoder().decode(firebaseCredentialsBase64.trim());
            log.info("Loading Firebase Admin credentials from FIREBASE_CREDENTIALS_BASE64");
            return new ByteArrayInputStream(decoded);
        }

        if (firebaseCredentialsJson != null && !firebaseCredentialsJson.isBlank()) {
            String raw = firebaseCredentialsJson.trim();
            if ((raw.startsWith("'") && raw.endsWith("'")) || (raw.startsWith("\"") && raw.endsWith("\"") && !raw.startsWith("{\""))) {
                raw = raw.substring(1, raw.length() - 1).trim();
            }
            if (!raw.startsWith("{")) {
                // Allow Base64-encoded JSON inside FIREBASE_CREDENTIALS_JSON as well
                byte[] decoded = Base64.getMimeDecoder().decode(raw);
                log.info("Loading Firebase Admin credentials from Base64-encoded FIREBASE_CREDENTIALS_JSON");
                return new ByteArrayInputStream(decoded);
            }
            log.info("Loading Firebase Admin credentials from FIREBASE_CREDENTIALS_JSON");
            return new ByteArrayInputStream(raw.getBytes(StandardCharsets.UTF_8));
        }

        if (firebaseCredentialsPath != null && !firebaseCredentialsPath.isBlank()) {
            Path path = Path.of(firebaseCredentialsPath.trim());
            if (Files.exists(path) && Files.isRegularFile(path)) {
                log.info("Loading Firebase Admin credentials from FIREBASE_CREDENTIALS_PATH ({})", path.getFileName());
                return Files.newInputStream(path);
            }
            log.warn("Configured firebase.credentials.path does not exist: {}", firebaseCredentialsPath);
        }

        // Local development fallback (git-ignored files only)
        for (String candidate : List.of("firebase-admin-sdk.json", "BACKEND/firebase-admin-sdk.json")) {
            Path path = Path.of(candidate);
            if (Files.exists(path) && Files.isRegularFile(path)) {
                log.info("Loading Firebase Admin credentials from local git-ignored file: {}", candidate);
                return Files.newInputStream(path);
            }
        }

        return null;
    }
}
