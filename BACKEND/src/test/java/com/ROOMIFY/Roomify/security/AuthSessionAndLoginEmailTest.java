package com.ROOMIFY.Roomify.security;

import com.ROOMIFY.Roomify.Component.JwtUtil;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.EmailService;
import com.ROOMIFY.Roomify.service.NotificationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:authsessiondb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "roomify.auth.login-alert-email.enabled=false"
})
public class AuthSessionAndLoginEmailTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private NotificationService notificationService;

    @SpyBean
    private EmailService emailService;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private User activeUser;
    private User firstLoginUser;
    private User suspendedUser;

    @BeforeEach
    void setUp() {
        Mockito.reset(emailService);
        doReturn(true).when(emailService).sendEmail(anyString(), anyString(), anyString(), anyString());

        String suffix = UUID.randomUUID().toString().substring(0, 8);

        activeUser = new User();
        activeUser.setName("Active Tenant " + suffix);
        activeUser.setEmail("active-" + suffix + "@roomify.test");
        activeUser.setPassword(passwordEncoder.encode("secret123"));
        activeUser.setRole(UserRole.TENANT);
        activeUser.setStatus("ACTIVE");
        activeUser.setWelcomeSent(true);
        activeUser.setCreatedAt(LocalDateTime.now());
        activeUser = userRepository.save(activeUser);

        firstLoginUser = new User();
        firstLoginUser.setName("First Login User " + suffix);
        firstLoginUser.setEmail("first-" + suffix + "@roomify.test");
        firstLoginUser.setPassword(passwordEncoder.encode("secret123"));
        firstLoginUser.setRole(UserRole.OWNER);
        firstLoginUser.setStatus("ACTIVE");
        firstLoginUser.setWelcomeSent(false);
        firstLoginUser.setCreatedAt(LocalDateTime.now());
        firstLoginUser = userRepository.save(firstLoginUser);

        suspendedUser = new User();
        suspendedUser.setName("Suspended User " + suffix);
        suspendedUser.setEmail("suspended-" + suffix + "@roomify.test");
        suspendedUser.setPassword(passwordEncoder.encode("secret123"));
        suspendedUser.setRole(UserRole.TENANT);
        suspendedUser.setStatus("SUSPENDED");
        suspendedUser.setWelcomeSent(true);
        suspendedUser.setCreatedAt(LocalDateTime.now());
        suspendedUser = userRepository.save(suspendedUser);
    }

    @Test
    @DisplayName("1. Normal login returns token with expiresAt & sessionDurationMs and does not send login alert email")
    void loginReturnsSessionExpiryAndSkipsRoutineEmail() throws Exception {
        long before = System.currentTimeMillis();
        String body = """
                {
                  "email": "%s",
                  "password": "secret123"
                }
                """.formatted(activeUser.getEmail());

        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        assertTrue(json.path("success").asBoolean());
        assertFalse(json.path("token").asText().isBlank());
        assertTrue(json.path("sessionDurationMs").asLong() > 0L);
        assertTrue(json.path("expiresAt").asLong() > before);

        // Give any async @Async dispatch a moment, then assert no email was sent for normal repeat login
        Thread.sleep(250);
        verify(emailService, never()).sendEmail(eq(activeUser.getEmail()), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("2. First login still sends welcome email once, never security alert email")
    void firstLoginSendsWelcomeEmailOnly() throws Exception {
        notificationService.notifyUserLogin(firstLoginUser, "127.0.0.1", "JUnit");

        verify(emailService, timeout(2000).times(1))
                .sendEmail(eq(firstLoginUser.getEmail()), anyString(), eq("Welcome to ROOMIFY!"), anyString());
        verify(emailService, never())
                .sendEmail(eq(firstLoginUser.getEmail()), anyString(), eq("ROOMIFY - Security Alert: New Sign-in Detected"), anyString());
    }

    @Test
    @DisplayName("3. /api/auth/me restores valid session with expiresAt and rejects expired or suspended sessions")
    void authMeEnforcesSessionExpiryAndSuspension() throws Exception {
        String validToken = jwtUtil.generateToken(activeUser.getEmail(), activeUser.getRole().name());

        MvcResult meRes = mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + validToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode meJson = objectMapper.readTree(meRes.getResponse().getContentAsString());
        assertTrue(meJson.path("success").asBoolean());
        assertEquals(activeUser.getEmail(), meJson.path("user").path("email").asText());
        assertTrue(meJson.path("expiresAt").asLong() > System.currentTimeMillis());
        assertTrue(meJson.path("sessionDurationMs").asLong() > 0L);

        // Expired JWT must return 401 Unauthorized
        String expiredToken = Jwts.builder()
                .setSubject(activeUser.getEmail())
                .claim("role", activeUser.getRole().name())
                .setIssuedAt(new Date(System.currentTimeMillis() - 120_000))
                .setExpiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS512)
                .compact();

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());

        // Missing header must return 401 Unauthorized
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        // Suspended user must return 403 Forbidden
        String suspendedToken = jwtUtil.generateToken(suspendedUser.getEmail(), suspendedUser.getRole().name());
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + suspendedToken))
                .andExpect(status().isForbidden());
    }
}
