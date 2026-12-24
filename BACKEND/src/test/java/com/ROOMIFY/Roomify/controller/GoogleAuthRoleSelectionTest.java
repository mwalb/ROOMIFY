package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:googleauthroledb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
public class GoogleAuthRoleSelectionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @SpyBean
    private AuthController authController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("New Google user must select exact role before account is created and can register as OWNER or FURNITURE_SELLER")
    void testNewGoogleUserPromptsRoleSelectionAndRegistersExactRole() throws Exception {
        String newOwnerEmail = "new.google.owner@roomify.tz";
        String fakeToken = "mock-google-token-owner";

        Mockito.doReturn(new AuthController.VerifiedGoogleProfile(newOwnerEmail, "Amina Owner", true))
                .when(authController).verifyGoogleProfile(fakeToken);

        // 1. Hitting /api/auth/google for a brand-new email must NOT auto-provision TENANT
        MvcResult loginResult = mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"" + fakeToken + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        assertFalse(loginJson.path("success").asBoolean(true));
        assertTrue(loginJson.path("requiresRoleSelection").asBoolean(false));
        assertEquals(newOwnerEmail, loginJson.path("email").asText());
        assertEquals("Amina Owner", loginJson.path("name").asText());
        assertTrue(userRepository.findByEmailIgnoreCase(newOwnerEmail).isEmpty());

        // 2. Completing registration with exact role OWNER creates an OWNER account
        String registerPayload = """
                {
                  "idToken": "mock-google-token-owner",
                  "role": "owner",
                  "phone": "0712000999",
                  "businessName": "Amina Homes",
                  "nidaNumber": "19920202-12345-00001-22",
                  "localAuthorityName": "Mwenyekiti Musa",
                  "localAuthorityPhone": "0713000888",
                  "localAuthorityArea": "Sinza",
                  "localAuthorityVillage": "Sinza Mori",
                  "localAuthorityDistrict": "Ubungo",
                  "localAuthorityRegion": "Dar es Salaam"
                }
                """;

        MvcResult regResult = mockMvc.perform(post("/api/auth/google/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        assertTrue(regJson.path("success").asBoolean(false));
        assertFalse(regJson.path("token").asText().isBlank());
        assertEquals("owner", regJson.path("user").path("role").asText().toLowerCase());

        User saved = userRepository.findByEmailIgnoreCase(newOwnerEmail).orElseThrow();
        assertEquals(UserRole.OWNER, saved.getRole());

        // 3. Subsequent /api/auth/google sign-in logs straight in with their existing OWNER role
        MvcResult reloginResult = mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"" + fakeToken + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode reloginJson = objectMapper.readTree(reloginResult.getResponse().getContentAsString());
        assertTrue(reloginJson.path("success").asBoolean(false));
        assertFalse(reloginJson.path("requiresRoleSelection").asBoolean(true));
        assertEquals("owner", reloginJson.path("user").path("role").asText().toLowerCase());
    }

    @Test
    @DisplayName("Google registration supports FURNITURE_SELLER and rejects restricted roles like DALALI or ADMIN")
    void testGoogleRegisterSellerAndRestrictedRoleRejection() throws Exception {
        String sellerEmail = "google.seller@roomify.tz";
        String sellerToken = "mock-google-token-seller";
        Mockito.doReturn(new AuthController.VerifiedGoogleProfile(sellerEmail, "Baraka Woodworks", true))
                .when(authController).verifyGoogleProfile(sellerToken);

        // DALALI must be rejected
        String dalaliPayload = """
                {
                  "idToken": "mock-google-token-seller",
                  "role": "dalali",
                  "phone": "0714000111"
                }
                """;
        mockMvc.perform(post("/api/auth/google/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dalaliPayload))
                .andExpect(status().isBadRequest());

        // FURNITURE_SELLER succeeds
        String sellerPayload = """
                {
                  "idToken": "mock-google-token-seller",
                  "role": "furniture_seller",
                  "phone": "0714000111",
                  "businessName": "Baraka Furniture Shop",
                  "locationArea": "Kariakoo",
                  "latitude": -6.816,
                  "longitude": 39.280
                }
                """;
        MvcResult sellerRes = mockMvc.perform(post("/api/auth/google/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sellerPayload))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode sellerJson = objectMapper.readTree(sellerRes.getResponse().getContentAsString());
        assertTrue(sellerJson.path("success").asBoolean(false));
        assertFalse(sellerJson.path("requiresRoleSelection").asBoolean(true));
        assertEquals("furniture_seller", sellerJson.path("user").path("role").asText().toLowerCase());

        // Subsequent Google sign-in logs straight into the seller account
        MvcResult sellerRelogin = mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"" + sellerToken + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode sellerReloginJson = objectMapper.readTree(sellerRelogin.getResponse().getContentAsString());
        assertTrue(sellerReloginJson.path("success").asBoolean(false));
        assertEquals("furniture_seller", sellerReloginJson.path("user").path("role").asText().toLowerCase());

        // Re-registering an already existing email returns 409 Conflict with a clear message
        mockMvc.perform(post("/api/auth/google/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sellerPayload))
                .andExpect(status().isConflict());

        // Alias "seller" also maps cleanly to FURNITURE_SELLER
        String aliasSellerEmail = "google.seller.alias@roomify.tz";
        String aliasSellerToken = "mock-google-token-seller-alias";
        Mockito.doReturn(new AuthController.VerifiedGoogleProfile(aliasSellerEmail, "Zuri Decor", true))
                .when(authController).verifyGoogleProfile(aliasSellerToken);
        String aliasPayload = """
                {
                  "idToken": "mock-google-token-seller-alias",
                  "role": "seller",
                  "phone": "0715000333",
                  "businessName": "Zuri Home Decor"
                }
                """;
        MvcResult aliasRes = mockMvc.perform(post("/api/auth/google/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aliasPayload))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode aliasJson = objectMapper.readTree(aliasRes.getResponse().getContentAsString());
        assertTrue(aliasJson.path("success").asBoolean(false));
        assertEquals("furniture_seller", aliasJson.path("user").path("role").asText().toLowerCase());

        // FUNDI registration via Google also succeeds and provisions initial Fundi profile
        String fundiEmail = "google.fundi@roomify.tz";
        String fundiToken = "mock-google-token-fundi";
        Mockito.doReturn(new AuthController.VerifiedGoogleProfile(fundiEmail, "Juma Fundi", true))
                .when(authController).verifyGoogleProfile(fundiToken);
        String fundiPayload = """
                {
                  "idToken": "mock-google-token-fundi",
                  "role": "fundi",
                  "phone": "0716000444",
                  "businessName": "Juma Fundi Umeme",
                  "locationArea": "Mwenge",
                  "latitude": -6.771,
                  "longitude": 39.228
                }
                """;
        MvcResult fundiRes = mockMvc.perform(post("/api/auth/google/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fundiPayload))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode fundiJson = objectMapper.readTree(fundiRes.getResponse().getContentAsString());
        assertTrue(fundiJson.path("success").asBoolean(false));
        assertEquals("fundi", fundiJson.path("user").path("role").asText().toLowerCase());
    }

    @Test
    @DisplayName("Database users_role_check constraint accepts every UserRole value including FURNITURE_SELLER and FUNDI")
    void testUsersRoleCheckConstraintAcceptsAllRoles() {
        for (UserRole role : UserRole.values()) {
            User u = new User();
            u.setName("Role Check " + role.name());
            u.setEmail("rolecheck." + role.name().toLowerCase() + "@roomify.tz");
            u.setPassword(passwordEncoder.encode("Secret123!"));
            u.setRole(role);
            u.setStatus("ACTIVE");
            u.setEmailVerified(true);

            User saved = userRepository.saveAndFlush(u);
            assertNotNull(saved.getId(), "Expected role " + role + " to persist under users_role_check");
            assertEquals(role, saved.getRole());
        }
    }
}
