package com.ROOMIFY.Roomify.service;

import com.ROOMIFY.Roomify.Component.JwtUtil;
import com.ROOMIFY.Roomify.model.*;
import com.ROOMIFY.Roomify.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:servicerequestdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
public class ServiceRequestWorkflowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ShopRepository shopRepository;

    @Autowired
    private FurnitureRepository furnitureRepository;

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private InAppNotificationRepository notificationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private User clientUser;
    private User otherClientUser;
    private User fundi1;
    private User fundi2;
    private User fundi3;
    private User fundi4;
    private User unverifiedFundi;

    private Shop shop1;
    private Shop shop2;
    private Shop shop3;
    private Shop shop4;
    private Shop unverifiedShop;

    private String clientToken;
    private String otherClientToken;
    private String fundi1Token;
    private String fundi2Token;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();
        serviceRequestRepository.deleteAll();
        furnitureRepository.deleteAll();
        shopRepository.deleteAll();

        clientUser = ensureUser("sr.client@roomify.tz", "Amina Tenant", UserRole.TENANT, true);
        otherClientUser = ensureUser("sr.other@roomify.tz", "John Owner", UserRole.OWNER, true);

        fundi1 = ensureUser("sr.fundi1@roomify.tz", "Musa Plumber 1", UserRole.FUNDI, true);
        fundi2 = ensureUser("sr.fundi2@roomify.tz", "Ali Plumber 2", UserRole.FUNDI, true);
        fundi3 = ensureUser("sr.fundi3@roomify.tz", "Juma Plumber 3", UserRole.FUNDI, true);
        fundi4 = ensureUser("sr.fundi4@roomify.tz", "Said Plumber 4", UserRole.FUNDI, true);
        unverifiedFundi = ensureUser("sr.fundi.unv@roomify.tz", "New Plumber", UserRole.FUNDI, false);

        // Client reference point: -6.7924, 39.2083 (Dar es Salaam center)
        shop1 = createFundiShop(fundi1, "Musa Plumbing", "Fundi Plumber", -6.7930, 39.2090, true, 4.5);
        shop2 = createFundiShop(fundi2, "Ali Plumbing", "Fundi Plumber", -6.7960, 39.2110, true, 4.8);
        shop3 = createFundiShop(fundi3, "Juma Plumbing", "Fundi Plumber", -6.8010, 39.2150, true, 4.2);
        shop4 = createFundiShop(fundi4, "Said Plumbing Far", "Fundi Plumber", -6.8800, 39.3000, true, 5.0);
        unverifiedShop = createFundiShop(unverifiedFundi, "New Plumbing", "Fundi Plumber", -6.7925, 39.2084, false, 0.0);

        clientToken = jwtUtil.generateToken(clientUser.getEmail(), UserRole.TENANT.name());
        otherClientToken = jwtUtil.generateToken(otherClientUser.getEmail(), UserRole.OWNER.name());
        fundi1Token = jwtUtil.generateToken(fundi1.getEmail(), UserRole.FUNDI.name());
        fundi2Token = jwtUtil.generateToken(fundi2.getEmail(), UserRole.FUNDI.name());
    }

    private User ensureUser(String email, String name, UserRole role, boolean verified) {
        return userRepository.findByEmail(email).map(u -> {
            u.setVerificationStatus(verified ? VerificationStatus.VERIFIED : VerificationStatus.PENDING);
            u.setRating(0.0);
            return userRepository.save(u);
        }).orElseGet(() -> {
            User user = new User();
            user.setEmail(email);
            user.setName(name);
            user.setRole(role);
            user.setPhone("0712000000");
            user.setPassword(passwordEncoder.encode("secret"));
            user.setEmailVerified(true);
            user.setStatus("ACTIVE");
            user.setVerificationStatus(verified ? VerificationStatus.VERIFIED : VerificationStatus.PENDING);
            user.setCreatedAt(LocalDateTime.now());
            return userRepository.save(user);
        });
    }

    private Shop createFundiShop(User owner, String name, String cat, double lat, double lng, boolean verified, double rating) {
        Shop s = new Shop();
        s.setOwnerId(owner.getId());
        s.setName(name);
        s.setSellerCategory(cat);
        s.setAddress("Kinondoni, Dar es Salaam");
        s.setLatitude(lat);
        s.setLongitude(lng);
        s.setContactPhone("0712345678");
        s.setWhatsappPhone("0712345678");
        s.setVerified(verified);
        s.setRating(rating);
        s.setRatingCount(verified ? 2 : 0);
        return shopRepository.save(s);
    }

    @Test
    @DisplayName("1. Full happy path: REQUESTED -> ACCEPTED -> IN_PROGRESS -> COMPLETED -> confirm & rate updates Fundi rating")
    void fullLifecycleAndRatingUpdate() throws Exception {
        String createPayload = """
                {
                  "fundiUserId": %d,
                  "shopId": %d,
                  "serviceCategory": "Plumber",
                  "description": "Fix leaking kitchen sink pipe",
                  "address": "Mikocheni B, Plot 42",
                  "latitude": -6.7924,
                  "longitude": 39.2083,
                  "preferredDate": "2026-12-28",
                  "quotedPrice": 35000
                }
                """.formatted(fundi1.getId(), shop1.getId());

        MvcResult createRes = mockMvc.perform(post("/api/service-requests")
                        .header("Authorization", "Bearer " + clientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data");
        long reqId = created.path("id").asLong();
        assertEquals("REQUESTED", created.path("status").asText());

        // Counter-offer by Fundi keeps REQUESTED status and updates quoted/agreed price
        mockMvc.perform(post("/api/service-requests/" + reqId + "/counter-offer")
                        .header("Authorization", "Bearer " + fundi1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":40000,\"note\":\"Includes new valve\"}"))
                .andExpect(status().isOk());

        // Accept by Fundi
        MvcResult acceptRes = mockMvc.perform(post("/api/service-requests/" + reqId + "/accept")
                        .header("Authorization", "Bearer " + fundi1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode accepted = objectMapper.readTree(acceptRes.getResponse().getContentAsString()).path("data");
        assertEquals("ACCEPTED", accepted.path("status").asText());
        assertEquals(40000.0, accepted.path("agreedPrice").asDouble(), 0.01);

        // Start by Fundi
        mockMvc.perform(post("/api/service-requests/" + reqId + "/start")
                        .header("Authorization", "Bearer " + fundi1Token))
                .andExpect(status().isOk());

        // Complete by Fundi
        mockMvc.perform(post("/api/service-requests/" + reqId + "/complete")
                        .header("Authorization", "Bearer " + fundi1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        // Client confirms completion
        mockMvc.perform(post("/api/service-requests/" + reqId + "/confirm")
                        .header("Authorization", "Bearer " + clientToken))
                .andExpect(status().isOk());

        // Client rates 5 stars
        MvcResult rateRes = mockMvc.perform(post("/api/service-requests/" + reqId + "/rate")
                        .header("Authorization", "Bearer " + clientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Fast and clean work\"}"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(5, objectMapper.readTree(rateRes.getResponse().getContentAsString()).path("data").path("rating").asInt());

        // Duplicate rating is rejected
        mockMvc.perform(post("/api/service-requests/" + reqId + "/rate")
                        .header("Authorization", "Bearer " + clientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4}"))
                .andExpect(status().isBadRequest());

        Shop refreshedShop = shopRepository.findById(shop1.getId()).orElseThrow();
        assertEquals(5.0, refreshedShop.getRating(), 0.01);
        assertEquals(1, refreshedShop.getRatingCount());
        User refreshedFundi = userRepository.findById(fundi1.getId()).orElseThrow();
        assertEquals(5.0, refreshedFundi.getRating(), 0.01);

        // Both parties received in-app notifications
        assertFalse(notificationRepository.findByUserIdOrderByCreatedAtDesc(fundi1.getId()).isEmpty());
        assertFalse(notificationRepository.findByUserIdOrderByCreatedAtDesc(clientUser.getId()).isEmpty());
    }

    @Test
    @DisplayName("2. Invalid status transitions and unauthorized callers are rejected")
    void enforceStatusFlowAndOwnership() throws Exception {
        ServiceRequest sr = new ServiceRequest();
        sr.setClientUserId(clientUser.getId());
        sr.setFundiUserId(fundi1.getId());
        sr.setShopId(shop1.getId());
        sr.setServiceCategory("Plumber");
        sr.setDescription("Unblock bathroom drain");
        sr.setAddress("Sinza");
        sr.setStatus(ServiceRequestStatus.REQUESTED);
        sr = serviceRequestRepository.save(sr);

        // Unauthenticated blocked
        mockMvc.perform(get("/api/service-requests/mine")).andExpect(status().is4xxClientError());

        // Client CANNOT accept, decline, start, complete or counter-offer
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/accept")
                        .header("Authorization", "Bearer " + clientToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/decline")
                        .header("Authorization", "Bearer " + clientToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/start")
                        .header("Authorization", "Bearer " + clientToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/complete")
                        .header("Authorization", "Bearer " + clientToken))
                .andExpect(status().isForbidden());

        // Wrong Fundi CANNOT accept
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/accept")
                        .header("Authorization", "Bearer " + fundi2Token))
                .andExpect(status().isForbidden());

        // Fundi CANNOT cancel, confirm, or rate
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/cancel")
                        .header("Authorization", "Bearer " + fundi1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/confirm")
                        .header("Authorization", "Bearer " + fundi1Token))
                .andExpect(status().isForbidden());

        // Invalid jumps from REQUESTED -> start / complete / rate
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/start")
                        .header("Authorization", "Bearer " + fundi1Token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/complete")
                        .header("Authorization", "Bearer " + fundi1Token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/rate")
                        .header("Authorization", "Bearer " + clientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5}"))
                .andExpect(status().isBadRequest());

        // Other client CANNOT cancel
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/cancel")
                        .header("Authorization", "Bearer " + otherClientToken))
                .andExpect(status().isForbidden());

        // Accept -> Start -> Client CANNOT cancel IN_PROGRESS
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/accept")
                        .header("Authorization", "Bearer " + fundi1Token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/start")
                        .header("Authorization", "Bearer " + fundi1Token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/service-requests/" + sr.getId() + "/cancel")
                        .header("Authorization", "Bearer " + clientToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("3. Quick request picks 3 nearest verified fundis and first accept closes the rest in one transaction")
    void quickRequestFirstAcceptWins() throws Exception {
        String quickPayload = """
                {
                  "serviceCategory": "Plumber",
                  "description": "Emergency burst water pipe",
                  "address": "Kinondoni Studio",
                  "latitude": -6.7924,
                  "longitude": 39.2083,
                  "preferredDate": "2026-12-26",
                  "quickRequest": true
                }
                """;

        MvcResult quickRes = mockMvc.perform(post("/api/service-requests/quick")
                        .header("Authorization", "Bearer " + clientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quickPayload))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode arr = objectMapper.readTree(quickRes.getResponse().getContentAsString()).path("data");
        assertEquals(3, arr.size());

        List<Long> selectedFundiIds = List.of(
                arr.get(0).path("fundiUserId").asLong(),
                arr.get(1).path("fundiUserId").asLong(),
                arr.get(2).path("fundiUserId").asLong()
        );
        // Nearest 3 verified fundis selected; unverified & far 4th fundi excluded
        assertTrue(selectedFundiIds.contains(fundi1.getId()));
        assertTrue(selectedFundiIds.contains(fundi2.getId()));
        assertTrue(selectedFundiIds.contains(fundi3.getId()));
        assertFalse(selectedFundiIds.contains(unverifiedFundi.getId()));
        assertFalse(selectedFundiIds.contains(fundi4.getId()));

        long reqForFundi1 = arr.get(0).path("id").asLong();
        long reqForFundi2 = arr.get(1).path("id").asLong();

        // Fundi 1 accepts first
        mockMvc.perform(post("/api/service-requests/" + reqForFundi1 + "/accept")
                        .header("Authorization", "Bearer " + fundi1Token))
                .andExpect(status().isOk());

        // Sibling requests must now be CANCELLED
        ServiceRequest sibling2 = serviceRequestRepository.findById(reqForFundi2).orElseThrow();
        assertEquals(ServiceRequestStatus.CANCELLED, sibling2.getStatus());

        // Fundi 2 cannot accept an already-closed quick request
        mockMvc.perform(post("/api/service-requests/" + reqForFundi2 + "/accept")
                        .header("Authorization", "Bearer " + fundi2Token))
                .andExpect(status().isBadRequest());
    }
}
