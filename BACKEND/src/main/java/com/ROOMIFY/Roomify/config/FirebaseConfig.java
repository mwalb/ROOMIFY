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

@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    @Value("${firebase.credentials.json:}")
    private String firebaseCredentialsJson;

    @Value("${firebase.credentials.path:}")
    private String firebaseCredentialsPath;

    @PostConstruct
    public void init() {
        if (!FirebaseApp.getApps().isEmpty()) {
            return;
        }

        try (InputStream credentialsStream = resolveCredentialsStream()) {
            if (credentialsStream == null) {
                log.warn("Firebase credentials not configured (FIREBASE_CREDENTIALS_JSON / FIREBASE_CREDENTIALS_PATH). Push notifications disabled.");
                return;
            }

            GoogleCredentials credentials = GoogleCredentials.fromStream(credentialsStream);
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(credentials)
                    .build();

            FirebaseApp.initializeApp(options);
            log.info("Firebase Admin SDK initialized successfully");
        } catch (IOException e) {
            log.error("Failed to initialize Firebase Admin SDK: {}", e.getMessage(), e);
        }
    }

    private InputStream resolveCredentialsStream() throws IOException {
        if (firebaseCredentialsJson != null && !firebaseCredentialsJson.isBlank()) {
            return new ByteArrayInputStream(firebaseCredentialsJson.trim().getBytes(StandardCharsets.UTF_8));
        }
        if (firebaseCredentialsPath != null && !firebaseCredentialsPath.isBlank()) {
            Path path = Path.of(firebaseCredentialsPath.trim());
            if (Files.exists(path) && Files.isRegularFile(path)) {
                return Files.newInputStream(path);
            }
            log.warn("Configured firebase.credentials.path does not exist: {}", firebaseCredentialsPath);
        }
        return null;
    }
}
