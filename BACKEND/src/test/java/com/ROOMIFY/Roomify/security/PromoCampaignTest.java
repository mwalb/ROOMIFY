package com.ROOMIFY.Roomify.security;

import com.ROOMIFY.Roomify.Component.JwtUtil;
import com.ROOMIFY.Roomify.model.PromoCampaign;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.repository.PromoCampaignRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.PromoCampaignService;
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
        "spring.datasource.url=jdbc:h2:mem:promocampaignsdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
public class PromoCampaignTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PromoCampaignService promoCampaignService;

    @Autowired
    private PromoCampaignRepository promoCampaignRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private User adminUser;
    private User tenantUser;

    @BeforeEach
    void setUp() {
        adminUser = ensureUser("promo_admin@roomify.com", "Promo Admin", UserRole.ADMIN);
        tenantUser = ensureUser("promo_tenant@roomify.com", "Promo Tenant", UserRole.TENANT);
    }

    private User ensureUser(String email, String name, UserRole role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setName(name);
            u.setRole(role);
            u.setPassword(passwordEncoder.encode("test-password"));
            u.setStatus("ACTIVE");
            u.setEmailVerified(true);
            return userRepository.save(u);
        });
    }

    @Test
    @DisplayName("Seasonal schedule rules match Christmas, cross-year New Year, and placement filters")
    void seasonalDateWindowEvaluation() {
        PromoCampaign christmas = new PromoCampaign();
        christmas.setTitle("Christmas Promo");
        christmas.setThemeKey("CHRISTMAS");
        christmas.setRecurrenceType("ANNUAL_FIXED_DATE");
        christmas.setStartMonthDay("12-20");
        christmas.setEndMonthDay("12-26");
        christmas.setPlacement("SPLASH");
        christmas.setActive(true);

        PromoCampaign newYear = new PromoCampaign();
        newYear.setTitle("New Year Promo");
        newYear.setThemeKey("NEW_YEAR");
        newYear.setRecurrenceType("ANNUAL_FIXED_DATE");
        newYear.setStartMonthDay("12-27");
        newYear.setEndMonthDay("01-05");
        newYear.setPlacement("ALL");
        newYear.setActive(true);

        assertTrue(promoCampaignService.isCampaignActive(christmas, LocalDateTime.of(2026, 12, 24, 15, 0)));
        assertFalse(promoCampaignService.isCampaignActive(christmas, LocalDateTime.of(2026, 12, 28, 12, 0)));

        // Cross-year wrap: Dec 31 and Jan 2 should both match 12-27..01-05
        assertTrue(promoCampaignService.isCampaignActive(newYear, LocalDateTime.of(2026, 12, 31, 23, 59)));
        assertTrue(promoCampaignService.isCampaignActive(newYear, LocalDateTime.of(2027, 1, 2, 9, 0)));
        assertFalse(promoCampaignService.isCampaignActive(newYear, LocalDateTime.of(2027, 1, 10, 9, 0)));

        assertTrue(promoCampaignService.matchesPlacement(christmas, "SPLASH"));
        assertFalse(promoCampaignService.matchesPlacement(christmas, "FURNITURE_MARKET"));
        assertTrue(promoCampaignService.matchesPlacement(newYear, "FURNITURE_MARKET"));
    }

    @Test
    @DisplayName("Public active read & tracking work while admin endpoints enforce ADMIN role")
    void publicAndAdminCampaignEndpoints() throws Exception {
        String adminToken = jwtUtil.generateToken(adminUser.getEmail(), adminUser.getRole().name());
        String tenantToken = jwtUtil.generateToken(tenantUser.getEmail(), tenantUser.getRole().name());

        // Seeded V4 holidays should be queryable publicly
        mockMvc.perform(get("/api/campaigns/active").param("placement", "ALL"))
                .andExpect(status().isOk());

        // Tenant cannot create or view admin campaigns
        mockMvc.perform(get("/api/admin/campaigns")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isForbidden());

        String createBody = """
                {
                  "title": "Eid Home Mubarak",
                  "subtitle": "Celebrate Eid with cozy dining sets",
                  "badgeText": "EID MUBARAK",
                  "ctaLabel": "Shop Now",
                  "targetRoute": "furniture_dashboard",
                  "themeKey": "EID",
                  "placement": "ALL",
                  "recurrenceType": "NONE",
                  "priority": 120,
                  "active": true
                }
                """;

        MvcResult createRes = mockMvc.perform(post("/api/admin/campaigns")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data");
        long id = created.path("id").asLong();
        assertTrue(id > 0);
        assertEquals("EID", created.path("themeKey").asText());

        // Track impression & click anonymously
        mockMvc.perform(post("/api/campaigns/" + id + "/track").param("eventType", "impression"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/campaigns/" + id + "/track").param("eventType", "click"))
                .andExpect(status().isOk());

        PromoCampaign updated = promoCampaignRepository.findById(id).orElseThrow();
        assertEquals(1L, updated.getImpressionsCount());
        assertEquals(1L, updated.getClicksCount());

        // Toggle & delete as admin
        mockMvc.perform(put("/api/admin/campaigns/" + id + "/toggle")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        assertFalse(promoCampaignRepository.findById(id).orElseThrow().isActive());

        mockMvc.perform(delete("/api/admin/campaigns/" + id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        assertTrue(promoCampaignRepository.findById(id).isEmpty());
    }
}
