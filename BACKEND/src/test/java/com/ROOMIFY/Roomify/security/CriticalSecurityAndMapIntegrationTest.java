package com.ROOMIFY.Roomify.security;

import com.ROOMIFY.Roomify.Component.JwtUtil;
import com.ROOMIFY.Roomify.model.Property;
import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.model.VerificationStatus;
import com.ROOMIFY.Roomify.repository.PropertyRepository;
import com.ROOMIFY.Roomify.repository.ReviewRepository;
import com.ROOMIFY.Roomify.repository.RoomRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.MediaStorageService;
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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:criticalauditdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
public class CriticalSecurityAndMapIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private MediaStorageService mediaStorageService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private User ownerA;
    private User ownerB;
    private User tenant;

    @BeforeEach
    void setUp() {
        reviewRepository.deleteAll();
        roomRepository.deleteAll();
        propertyRepository.deleteAll();

        ownerA = ensureUser("crit_owner_a@roomify.com", "Owner A", UserRole.OWNER);
        ownerB = ensureUser("crit_owner_b@roomify.com", "Owner B", UserRole.OWNER);
        tenant = ensureUser("crit_tenant@roomify.com", "Tenant User", UserRole.TENANT);
    }

    private User ensureUser(String email, String name, UserRole role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setEmail(email);
            user.setName(name);
            user.setRole(role);
            user.setPassword(passwordEncoder.encode("test-password-placeholder"));
            user.setEmailVerified(true);
            user.setStatus("ACTIVE");
            user.setVerificationStatus(VerificationStatus.VERIFIED);
            user.setCreatedAt(LocalDateTime.now());
            return userRepository.save(user);
        });
    }

    @Test
    @DisplayName("1. Property GET is public, while anonymous/spoofed POST and sync-shared-media are rejected")
    void propertyMutationsRequireAuthenticatedOwner() throws Exception {
        mockMvc.perform(get("/api/properties")).andExpect(status().isOk());

        // Anonymous request even with spoofed ownerId must be rejected
        String spoofedPayload = String.format(
                "{\"title\":\"Spoofed Complex\",\"ownerId\":%d,\"latitude\":-6.79,\"longitude\":39.20,\"address\":\"Sinza, Dar es Salaam\"}",
                ownerA.getId()
        );
        mockMvc.perform(post("/api/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(spoofedPayload))
                .andExpect(status().is4xxClientError());

        // Owner B cannot create property under Owner A's ID
        String ownerBToken = jwtUtil.generateToken(ownerB.getEmail(), UserRole.OWNER.name());
        mockMvc.perform(post("/api/properties")
                        .header("Authorization", "Bearer " + ownerBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(spoofedPayload))
                .andExpect(status().isForbidden());

        // Owner A can create their own property
        String ownerAToken = jwtUtil.generateToken(ownerA.getEmail(), UserRole.OWNER.name());
        String validPayload = "{\"title\":\"Sinza Heights\",\"latitude\":-6.79,\"longitude\":39.20,\"address\":\"Sinza Mori, Kinondoni, Dar es Salaam\"}";
        MvcResult createRes = mockMvc.perform(post("/api/properties")
                        .header("Authorization", "Bearer " + ownerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode createdRoot = objectMapper.readTree(createRes.getResponse().getContentAsString());
        long propertyId = createdRoot.path("data").path("id").asLong();
        assertTrue(propertyId > 0);
        assertEquals(ownerA.getId(), createdRoot.path("data").path("ownerId").asLong());

        // Create a unit under Owner A's property
        Property property = propertyRepository.findById(propertyId).orElseThrow();
        Room unit = new Room();
        unit.setProperty(property);
        unit.setPostedBy(ownerA.getId());
        unit.setTitle("Unit 101");
        unit.setPrice(250000.0);
        unit.setLatitude(-6.79);
        unit.setLongitude(39.20);
        unit.setStatus("AVAILABLE");
        unit.setAvailable(true);
        unit.setVerificationStatus(VerificationStatus.VERIFIED);
        Room savedUnit = roomRepository.save(unit);

        // Anonymous and Owner B cannot call sync-shared-media on Owner A's building
        mockMvc.perform(post("/api/properties/" + propertyId + "/sync-shared-media")
                        .param("sourceUnitId", String.valueOf(savedUnit.getId())))
                .andExpect(status().is4xxClientError());

        mockMvc.perform(post("/api/properties/" + propertyId + "/sync-shared-media")
                        .header("Authorization", "Bearer " + ownerBToken)
                        .param("sourceUnitId", String.valueOf(savedUnit.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("2. Review GET is public, while POST requires auth and binds author to JWT user")
    void reviewsRequireAuthAndPreventUserImpersonation() throws Exception {
        mockMvc.perform(get("/api/reviews/room/1")).andExpect(status().isOk());

        String reviewJson = String.format(
                "{\"roomId\":1,\"userId\":%d,\"userName\":\"Fake Admin\",\"rating\":5,\"comment\":\"Great room\"}",
                ownerA.getId()
        );

        // Anonymous review submission rejected
        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson))
                .andExpect(status().is4xxClientError());

        // Authenticated tenant submits review; backend must override userId/userName with tenant
        String tenantToken = jwtUtil.generateToken(tenant.getEmail(), UserRole.TENANT.name());
        MvcResult res = mockMvc.perform(post("/api/reviews")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode data = objectMapper.readTree(res.getResponse().getContentAsString()).path("data");
        assertEquals(tenant.getId(), data.path("userId").asLong());
        assertEquals(tenant.getName(), data.path("userName").asText());
    }

    @Test
    @DisplayName("3. AI endpoints require authentication")
    void aiEndpointsRequireAuth() throws Exception {
        mockMvc.perform(post("/api/ai/visualize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"style\":\"Modern\",\"furniture\":[\"Bed\"]}"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("4. /api/rooms/map handles null optional filters without 500 error")
    void roomsMapViewportHandlesOptionalNullFilters() throws Exception {
        Room room = new Room();
        room.setTitle("Map Verified Room");
        room.setCategory("Single Room");
        room.setPropertyType("Single Room");
        room.setPrice(200000.0);
        room.setLatitude(-6.7924);
        room.setLongitude(39.2083);
        room.setAddress("Sinza, Dar es Salaam");
        room.setPostedBy(ownerA.getId());
        room.setStatus("AVAILABLE");
        room.setAvailable(true);
        room.setVerificationStatus(VerificationStatus.VERIFIED);
        roomRepository.save(room);

        // Matches failing query in web console (category=null, maxBudget=null, status=AVAILABLE)
        MvcResult mapResult = mockMvc.perform(get("/api/rooms/map")
                        .param("minLat", "-6.9966")
                        .param("maxLat", "-6.5882")
                        .param("minLng", "38.9062")
                        .param("maxLng", "39.5104")
                        .param("zoom", "15")
                        .param("status", "AVAILABLE"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode markers = objectMapper.readTree(mapResult.getResponse().getContentAsString());
        assertTrue(markers.isArray());
        assertEquals(1, markers.size());
        assertEquals("Map Verified Room", markers.get(0).path("title").asText());

        // Also verify category + budget filtering and /inspect endpoint
        mockMvc.perform(get("/api/rooms/map")
                        .param("minLat", "-7.0")
                        .param("maxLat", "-6.5")
                        .param("minLng", "38.9")
                        .param("maxLng", "39.5")
                        .param("zoom", "15")
                        .param("category", "Single")
                        .param("maxBudget", "250000")
                        .param("status", "AVAILABLE"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/rooms/map/inspect")
                        .param("minLat", "-7.0")
                        .param("maxLat", "-6.5")
                        .param("minLng", "38.9")
                        .param("maxLng", "39.5")
                        .param("status", "AVAILABLE"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("5. MediaStorageService persists bytes in DB fallback when local disk file is wiped")
    void mediaStorageFallbackSurvivesDiskWipe() throws Exception {
        String urlPath = "/uploads/properties/999/images/" + UUID.randomUUID() + ".jpg";
        byte[] sampleBytes = "fake-jpeg-binary-payload".getBytes(StandardCharsets.UTF_8);

        mediaStorageService.storeMedia(urlPath, "image/jpeg", sampleBytes);

        // Simulate Fly.io ephemeral container disk wipe by deleting local file
        String relKey = urlPath.substring("/uploads/".length());
        Path diskFile = mediaStorageService.getUploadBasePath().resolve(relKey);
        Files.deleteIfExists(diskFile);
        assertFalse(Files.exists(diskFile));

        Optional<MediaStorageService.StoredMedia> restored = mediaStorageService.findMedia(urlPath);
        assertTrue(restored.isPresent(), "Media should still be served from database fallback after disk wipe");
        assertArrayEquals(sampleBytes, restored.get().bytes());
        assertEquals("image/jpeg", restored.get().contentType());
    }

    @Test
    @DisplayName("6. Strict IDOR & unpublished/draft room/property enumeration controls")
    void idorAndUnpublishedPropertyEnumerationBlocked() throws Exception {
        Property draftProperty = new Property();
        draftProperty.setTitle("Secret Draft Complex");
        draftProperty.setOwnerId(ownerA.getId());
        draftProperty.setLatitude(-6.78);
        draftProperty.setLongitude(39.22);
        draftProperty.setAddress("Mikocheni, Dar es Salaam");
        draftProperty.setStatus("DRAFT");
        draftProperty.setCreatedAt(LocalDateTime.now());
        draftProperty.setUpdatedAt(LocalDateTime.now());
        draftProperty = propertyRepository.save(draftProperty);

        Room draftRoom = new Room();
        draftRoom.setProperty(draftProperty);
        draftRoom.setPostedBy(ownerA.getId());
        draftRoom.setTitle("Owner A Draft Room");
        draftRoom.setPrice(300000.0);
        draftRoom.setLatitude(-6.78);
        draftRoom.setLongitude(39.22);
        draftRoom.setStatus("DRAFT");
        draftRoom.setAvailable(false);
        draftRoom.setVerificationStatus(VerificationStatus.PENDING);
        draftRoom = roomRepository.save(draftRoom);

        Room verifiedRoom = new Room();
        verifiedRoom.setPostedBy(ownerA.getId());
        verifiedRoom.setTitle("Owner A Verified Room");
        verifiedRoom.setPrice(250000.0);
        verifiedRoom.setLatitude(-6.79);
        verifiedRoom.setLongitude(39.21);
        verifiedRoom.setStatus("AVAILABLE");
        verifiedRoom.setAvailable(true);
        verifiedRoom.setFeatured(true);
        verifiedRoom.setVerificationStatus(VerificationStatus.VERIFIED);
        verifiedRoom = roomRepository.save(verifiedRoom);

        Room unownedRoom = new Room();
        unownedRoom.setPostedBy(null);
        unownedRoom.setTitle("Legacy Unowned Room");
        unownedRoom.setPrice(180000.0);
        unownedRoom.setLatitude(-6.80);
        unownedRoom.setLongitude(39.23);
        unownedRoom.setStatus("AVAILABLE");
        unownedRoom.setAvailable(true);
        unownedRoom.setVerificationStatus(VerificationStatus.VERIFIED);
        unownedRoom = roomRepository.save(unownedRoom);

        String ownerAToken = jwtUtil.generateToken(ownerA.getEmail(), UserRole.OWNER.name());
        String ownerBToken = jwtUtil.generateToken(ownerB.getEmail(), UserRole.OWNER.name());
        String tenantToken = jwtUtil.generateToken(tenant.getEmail(), UserRole.TENANT.name());

        // Anonymous & tenant cannot inspect draft/pending room or draft property directly
        mockMvc.perform(get("/api/rooms/" + draftRoom.getId()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/rooms/" + draftRoom.getId())
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/rooms/map/inspect")
                        .param("roomId", String.valueOf(draftRoom.getId())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/properties/" + draftProperty.getId()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/rooms/property/" + draftProperty.getId()))
                .andExpect(status().isForbidden());

        // Draft/pending room must be excluded from public list/search/featured/available endpoints
        for (String publicEndpoint : List.of(
                "/api/rooms",
                "/api/rooms/available",
                "/api/rooms/search?keyword=Room",
                "/api/rooms/price-range?min=0&max=500000",
                "/api/rooms/featured"
        )) {
            MvcResult listRes = mockMvc.perform(get(publicEndpoint))
                    .andExpect(status().isOk())
                    .andReturn();
            String body = listRes.getResponse().getContentAsString();
            assertFalse(body.contains("Owner A Draft Room"), "Draft room leaked in " + publicEndpoint);
            assertTrue(body.contains("Owner A Verified Room"), "Verified room missing from " + publicEndpoint);
        }

        // Owner A can view their own draft property and draft room
        mockMvc.perform(get("/api/rooms/" + draftRoom.getId())
                        .header("Authorization", "Bearer " + ownerAToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/properties/" + draftProperty.getId())
                        .header("Authorization", "Bearer " + ownerAToken))
                .andExpect(status().isOk());

        // Owner B receives 403 on Owner A's rooms, owner listings, and mutations
        mockMvc.perform(get("/api/rooms/" + verifiedRoom.getId())
                        .header("Authorization", "Bearer " + ownerBToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/rooms/owner/" + ownerA.getId())
                        .header("Authorization", "Bearer " + ownerBToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/properties/owner/" + ownerA.getId())
                        .header("Authorization", "Bearer " + ownerBToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/rooms/" + verifiedRoom.getId() + "/rented")
                        .header("Authorization", "Bearer " + ownerBToken))
                .andExpect(status().isForbidden());

        MockMultipartFile sampleImage = new MockMultipartFile(
                "images", "hack.jpg", "image/jpeg", "fake-bytes".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/rooms/" + verifiedRoom.getId() + "/images")
                        .file(sampleImage)
                        .header("Authorization", "Bearer " + ownerBToken))
                .andExpect(status().isForbidden());

        // Owner B must NOT hijack an unowned legacy room (postedBy == null)
        mockMvc.perform(multipart("/api/rooms/" + unownedRoom.getId() + "/images")
                        .file(sampleImage)
                        .header("Authorization", "Bearer " + ownerBToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("7. Building-level media hydrates onto units and /uploads returns cross-origin CORP header")
    void buildingMediaHydratesOntoUnitsAndUploadsExposeCorpHeader() throws Exception {
        String buildingPhotoPath = "/uploads/properties/777/images/" + UUID.randomUUID() + ".jpg";
        byte[] sampleBytes = "jpeg-image-data".getBytes(StandardCharsets.UTF_8);
        mediaStorageService.storeMedia(buildingPhotoPath, "image/jpeg", sampleBytes);

        Property building = new Property();
        building.setTitle("Mikocheni Plaza");
        building.setOwnerId(ownerA.getId());
        building.setLatitude(-6.77);
        building.setLongitude(39.24);
        building.setAddress("Mikocheni B, Dar es Salaam");
        building.setStatus("AVAILABLE");
        building.setImages(List.of(buildingPhotoPath));
        building.setCreatedAt(LocalDateTime.now());
        building.setUpdatedAt(LocalDateTime.now());
        building = propertyRepository.save(building);

        Room unit = new Room();
        unit.setProperty(building);
        unit.setPostedBy(ownerA.getId());
        unit.setTitle("Unit B2");
        unit.setPrice(350000.0);
        unit.setLatitude(-6.77);
        unit.setLongitude(39.24);
        unit.setStatus("AVAILABLE");
        unit.setAvailable(true);
        unit.setVerificationStatus(VerificationStatus.VERIFIED);
        unit = roomRepository.save(unit);

        // Unverified/draft unit inside same building must NOT leak in PropertyResponseDTO
        Room draftUnit = new Room();
        draftUnit.setProperty(building);
        draftUnit.setPostedBy(ownerA.getId());
        draftUnit.setTitle("Hidden Draft Unit");
        draftUnit.setPrice(400000.0);
        draftUnit.setLatitude(-6.77);
        draftUnit.setLongitude(39.24);
        draftUnit.setStatus("DRAFT");
        draftUnit.setAvailable(false);
        draftUnit.setVerificationStatus(VerificationStatus.PENDING);
        roomRepository.save(draftUnit);

        // /api/rooms/{unitId} hydrates parent building photo
        MvcResult roomRes = mockMvc.perform(get("/api/rooms/" + unit.getId()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode roomJson = objectMapper.readTree(roomRes.getResponse().getContentAsString());
        assertTrue(roomJson.path("images").toString().contains(buildingPhotoPath));

        // /api/rooms/property/{propId} hydrates parent building photo and hides draft unit
        MvcResult propRoomsRes = mockMvc.perform(get("/api/rooms/property/" + building.getId()))
                .andExpect(status().isOk())
                .andReturn();
        String propRoomsBody = propRoomsRes.getResponse().getContentAsString();
        assertTrue(propRoomsBody.contains(buildingPhotoPath));
        assertFalse(propRoomsBody.contains("Hidden Draft Unit"));

        // /api/properties/{propId} DTO units hydrate building photo and filter out draft unit
        MvcResult propDtoRes = mockMvc.perform(get("/api/properties/" + building.getId()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode propUnits = objectMapper.readTree(propDtoRes.getResponse().getContentAsString()).path("data").path("units");
        assertEquals(1, propUnits.size());
        assertTrue(propUnits.get(0).path("images").toString().contains(buildingPhotoPath));

        // /api/rooms/map/inspect?buildingId=... hydrates building photo and filters out draft unit
        MvcResult inspectRes = mockMvc.perform(get("/api/rooms/map/inspect")
                        .param("buildingId", String.valueOf(building.getId())))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode inspectUnits = objectMapper.readTree(inspectRes.getResponse().getContentAsString()).path("data");
        assertEquals(1, inspectUnits.size());
        assertTrue(inspectUnits.get(0).path("images").toString().contains(buildingPhotoPath));

        // /uploads/... returns Cross-Origin-Resource-Policy: cross-origin
        mockMvc.perform(get(buildingPhotoPath))
                .andExpect(status().isOk())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "cross-origin"));
    }
}
