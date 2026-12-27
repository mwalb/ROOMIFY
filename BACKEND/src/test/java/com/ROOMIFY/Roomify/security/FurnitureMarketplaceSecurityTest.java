package com.ROOMIFY.Roomify.security;

import com.ROOMIFY.Roomify.Component.JwtUtil;
import com.ROOMIFY.Roomify.model.Furniture;
import com.ROOMIFY.Roomify.model.Shop;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.model.VerificationStatus;
import com.ROOMIFY.Roomify.repository.FurnitureRepository;
import com.ROOMIFY.Roomify.repository.ShopRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:marketsecuritydb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
public class FurnitureMarketplaceSecurityTest {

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
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private User sellerA;
    private User sellerB;
    private User tenantUser;
    private User adminUser;

    @BeforeEach
    void setUp() {
        furnitureRepository.deleteAll();
        shopRepository.deleteAll();
        sellerA = ensureUser("sellera@roomify.com", "Seller A", UserRole.FURNITURE_SELLER);
        sellerB = ensureUser("sellerb@roomify.com", "Seller B", UserRole.FURNITURE_SELLER);
        tenantUser = ensureUser("market_tenant@roomify.com", "Tenant Buyer", UserRole.TENANT);
        adminUser = ensureUser("market_admin@roomify.com", "Market Admin", UserRole.ADMIN);
    }

    private User ensureUser(String email, String name, UserRole role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setEmail(email);
            user.setName(name);
            user.setRole(role);
            user.setPassword(passwordEncoder.encode("test-password"));
            user.setEmailVerified(true);
            user.setStatus("ACTIVE");
            user.setVerificationStatus(VerificationStatus.VERIFIED);
            user.setCreatedAt(LocalDateTime.now());
            return userRepository.save(user);
        });
    }

    @Test
    @DisplayName("1. Public GET /api/furniture and /api/shops succeed without authentication")
    void publicMarketplaceReadsAllowed() throws Exception {
        mockMvc.perform(get("/api/furniture")).andExpect(status().isOk());
        mockMvc.perform(get("/api/shops")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("2. Unauthenticated or non-seller POST to shops/furniture is rejected")
    void unauthenticatedAndNonSellerMutationsBlocked() throws Exception {
        String shopJson = "{\"name\":\"Unauthorized Shop\",\"contactPhone\":\"0700000001\"}";
        String furnJson = "{\"title\":\"Sofa\",\"price\":100000}";

        mockMvc.perform(post("/api/shops").contentType(MediaType.APPLICATION_JSON).content(shopJson))
                .andExpect(status().is4xxClientError());
        mockMvc.perform(post("/api/furniture").contentType(MediaType.APPLICATION_JSON).content(furnJson))
                .andExpect(status().is4xxClientError());

        String tenantToken = jwtUtil.generateToken(tenantUser.getEmail(), UserRole.TENANT.name());
        mockMvc.perform(post("/api/shops")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shopJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/furniture")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(furnJson))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("3. Official FURNITURE_SELLER can manage own shop, furniture, and analytics, while Seller B is isolated")
    void sellerOwnershipAndCrossSellerIsolation() throws Exception {
        String tokenA = jwtUtil.generateToken(sellerA.getEmail(), UserRole.FURNITURE_SELLER.name());
        String tokenB = jwtUtil.generateToken(sellerB.getEmail(), UserRole.FURNITURE_SELLER.name());
        String adminToken = jwtUtil.generateToken(adminUser.getEmail(), UserRole.ADMIN.name());

        // Seller A creates shop
        MvcResult shopRes = mockMvc.perform(post("/api/shops")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Amani Furniture\",\"contactPhone\":\"0711111111\",\"address\":\"Sinza\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long shopId = objectMapper.readTree(shopRes.getResponse().getContentAsString()).path("data").path("id").asLong();
        assertTrue(shopId > 0);
        assertFalse(objectMapper.readTree(shopRes.getResponse().getContentAsString()).path("data").path("verified").asBoolean());

        // Seller B cannot overwrite Seller A's shop via PUT or POST hijack
        mockMvc.perform(put("/api/shops/" + shopId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hijacked\"}"))
                .andExpect(status().isForbidden());

        // Seller A creates furniture under their shop
        MvcResult furnRes = mockMvc.perform(post("/api/furniture")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"King Bed\",\"price\":450000,\"shopId\":" + shopId + ",\"stockQuantity\":3}"))
                .andExpect(status().isOk())
                .andReturn();
        long furnId = objectMapper.readTree(furnRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Seller B cannot post under Seller A's shop
        mockMvc.perform(post("/api/furniture")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Fake Item\",\"price\":1000,\"shopId\":" + shopId + "}"))
                .andExpect(status().isForbidden());

        // Seller B cannot edit, boost, or delete Seller A's furniture
        mockMvc.perform(put("/api/furniture/" + furnId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hacked\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/furniture/" + furnId + "/boost?durationDays=7&paymentRef=MPESA123")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/furniture/" + furnId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        // Seller A cannot self-verify their shop; Admin can
        mockMvc.perform(put("/api/shops/" + shopId + "/verify")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());
        MvcResult verifyRes = mockMvc.perform(put("/api/shops/" + shopId + "/verify?verified=true")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(objectMapper.readTree(verifyRes.getResponse().getContentAsString()).path("data").path("verified").asBoolean());

        // Seller A can boost with paymentRef, update, access /my, and access /api/analytics
        mockMvc.perform(post("/api/furniture/" + furnId + "/boost?durationDays=7&paymentRef=MPESA_OK")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/furniture/my").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/shops/my").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/analytics/top-rooms").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        // Anonymous buyer tracking succeeds
        mockMvc.perform(post("/api/furniture/" + furnId + "/track?event=view"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/shops/" + shopId + "/track?event=whatsapp"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("4. Official FUNDI can manage service profile, rate cards, appear on Market Map with sellerUserId, and chat directly with tenants")
    void fundiWorkspaceMarketMapAndDirectChat() throws Exception {
        User fundiUser = ensureUser("fundi.umeme@roomify.com", "Hassan Fundi", UserRole.FUNDI);
        String fundiToken = jwtUtil.generateToken(fundiUser.getEmail(), UserRole.FUNDI.name());
        String tenantToken = jwtUtil.generateToken(tenantUser.getEmail(), UserRole.TENANT.name());

        // Fundi creates their official service profile
        MvcResult shopRes = mockMvc.perform(post("/api/shops")
                        .header("Authorization", "Bearer " + fundiToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hassan Fundi Umeme\",\"sellerCategory\":\"Fundi Umeme\",\"contactPhone\":\"0718888999\",\"address\":\"Mwenge\",\"latitude\":-6.771,\"longitude\":39.228}"))
                .andExpect(status().isOk())
                .andReturn();
        long fundiProfileId = objectMapper.readTree(shopRes.getResponse().getContentAsString()).path("data").path("id").asLong();
        assertTrue(fundiProfileId > 0);

        // Fundi publishes a service rate card under their profile
        mockMvc.perform(post("/api/furniture")
                        .header("Authorization", "Bearer " + fundiToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Full House Electrical Wiring\",\"price\":120000,\"category\":\"Fundi Umeme\",\"shopId\":" + fundiProfileId + "}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/shops/my").header("Authorization", "Bearer " + fundiToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/furniture/my").header("Authorization", "Bearer " + fundiToken))
                .andExpect(status().isOk());

        // Market map returns FUNDI marker with sellerUserId for direct in-app chat
        MvcResult mapRes = mockMvc.perform(get("/api/shops/map-markers?listingType=FUNDI"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode markers = objectMapper.readTree(mapRes.getResponse().getContentAsString()).path("data");
        assertTrue(markers.isArray() && markers.size() >= 1);
        boolean foundFundiMarker = false;
        for (JsonNode m : markers) {
            if (m.path("shopId").asLong() == fundiProfileId) {
                foundFundiMarker = true;
                assertEquals("FUNDI", m.path("type").asText());
                assertEquals(fundiUser.getId().longValue(), m.path("sellerUserId").asLong());
            }
        }
        assertTrue(foundFundiMarker, "Expected FUNDI marker with sellerUserId in /api/shops/map-markers");

        // Tenant sends a direct non-room inquiry message to Fundi
        String msgPayload = "{\"receiverId\":" + fundiUser.getId() + ",\"content\":\"Habari Fundi, nahitaji huduma ya umeme\",\"roomId\":0,\"roomTitle\":\"Service: Fundi Umeme\"}";
        mockMvc.perform(post("/api/chat/send")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(msgPayload))
                .andExpect(status().isOk());

        // Fundi retrieves conversations & direct chat history without roomId
        MvcResult convRes = mockMvc.perform(get("/api/chat/conversations/" + fundiUser.getId())
                        .header("Authorization", "Bearer " + fundiToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode convs = objectMapper.readTree(convRes.getResponse().getContentAsString()).path("data");
        assertTrue(convs.isArray() && convs.size() >= 1);
        assertEquals("Service: Fundi Umeme", convs.get(0).path("roomTitle").asText());

        MvcResult histRes = mockMvc.perform(get("/api/chat/history?user1=" + fundiUser.getId() + "&user2=" + tenantUser.getId() + "&roomId=0")
                        .header("Authorization", "Bearer " + fundiToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode hist = objectMapper.readTree(histRes.getResponse().getContentAsString()).path("data");
        assertTrue(hist.isArray() && hist.size() == 1);
    }

    @Test
    @DisplayName("5. Peer-to-peer USED_MOVING_OUT items round-trip Tanzanian marketplace fields and filter on Market Map")
    void movingOutSaleAndTanzanianMarketplaceFilters() throws Exception {
        String tenantToken = jwtUtil.generateToken(tenantUser.getEmail(), UserRole.TENANT.name());
        String otherToken = jwtUtil.generateToken(sellerA.getEmail(), UserRole.FURNITURE_SELLER.name());

        // Non-moving-out post by tenant stays blocked
        mockMvc.perform(post("/api/furniture")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Commercial Bed\",\"price\":450000,\"supplyType\":\"READY_MADE\"}"))
                .andExpect(status().isForbidden());

        // Peer-to-peer USED_MOVING_OUT sale without shopId succeeds for authenticated tenant
        String movingOutJson = "{"
                + "\"title\":\"5x6 Bed Moving Out\","
                + "\"price\":220000,"
                + "\"supplyType\":\"USED_MOVING_OUT\","
                + "\"priceMode\":\"NEGOTIABLE\","
                + "\"mtaa\":\"Mwenge\","
                + "\"deliveryMode\":\"FREE_DELIVERY\","
                + "\"assemblyIncluded\":true,"
                + "\"recommendedTransport\":\"KIRIKUU\","
                + "\"payOnDelivery\":true,"
                + "\"installmentsAccepted\":false,"
                + "\"latitude\":-6.771,"
                + "\"longitude\":39.228"
                + "}";
        MvcResult createRes = mockMvc.perform(post("/api/furniture")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(movingOutJson))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode data = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data");
        long itemId = data.path("id").asLong();
        assertEquals("USED_MOVING_OUT", data.path("supplyType").asText());
        assertEquals("NEGOTIABLE", data.path("priceMode").asText());
        assertEquals("Mwenge", data.path("mtaa").asText());
        assertEquals("FREE_DELIVERY", data.path("deliveryMode").asText());
        assertTrue(data.path("assemblyIncluded").asBoolean());
        assertEquals("KIRIKUU", data.path("recommendedTransport").asText());
        assertTrue(data.path("payOnDelivery").asBoolean());

        // Another user cannot delete tenant's moving-out item
        mockMvc.perform(delete("/api/furniture/" + itemId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        // Market map filters by supplyType & freeDelivery & payOnDelivery
        MvcResult mapRes = mockMvc.perform(get("/api/shops/map-markers?listingType=USED_MOVING_OUT&freeDelivery=true&payOnDelivery=true"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode markers = objectMapper.readTree(mapRes.getResponse().getContentAsString()).path("data");
        assertTrue(markers.isArray() && markers.size() == 1);
        assertEquals("item_" + itemId, markers.get(0).path("id").asText());
        assertEquals("USED_MOVING_OUT", markers.get(0).path("supplyType").asText());
        assertEquals("NEGOTIABLE", markers.get(0).path("priceMode").asText());
        assertTrue(markers.get(0).path("freeDelivery").asBoolean());
        assertTrue(markers.get(0).path("payOnDelivery").asBoolean());
    }
}
