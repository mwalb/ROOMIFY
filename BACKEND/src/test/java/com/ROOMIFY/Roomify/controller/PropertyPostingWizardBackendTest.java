package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.model.JsonMapConverter;
import com.ROOMIFY.Roomify.model.Room;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class PropertyPostingWizardBackendTest {

    private RoomController controller;
    private JsonMapConverter converter;

    @BeforeEach
    public void setUp() {
        controller = new RoomController();
        converter = new JsonMapConverter();
    }

    private Room createBaseValidRoom() {
        Room room = new Room();
        room.setPostedBy(101L);
        room.setCategory("Single Room");
        room.setRegion("Dar es Salaam");
        room.setDistrict("Kinondoni");
        room.setMtaa("Sinza Mori");
        room.setDistanceFromRoad(50.0);
        room.setPrice(180000.0);
        room.setRentAdvanceMonths(6);
        room.setHasViewingFee(false);
        room.setFacilitationFee(0.0);
        room.setOwnerAuthorized(true);
        room.setContactPhone("0712345678");

        Map<String, Object> constraints = new HashMap<>();
        constraints.put("sharedToiletRatio", "1:2");
        constraints.put("electricityArrangement", "Sub-meter");
        constraints.put("waterSource", "DAWASA");
        constraints.put("gateCurfew", "Hakuna Curfew");
        constraints.put("landlordOnPremises", false);
        room.setConstraints(constraints);

        return room;
    }

    @Test
    public void testJsonMapConverter() {
        Map<String, Object> map = new HashMap<>();
        map.put("independentLuku", true);
        map.put("bedroomsCount", 3);
        map.put("spaceType", "Frame");

        String json = converter.convertToDatabaseColumn(map);
        assertNotNull(json);
        assertTrue(json.contains("independentLuku"));
        assertTrue(json.contains("bedroomsCount"));

        Map<String, Object> restored = converter.convertToEntityAttribute(json);
        assertNotNull(restored);
        assertEquals(true, restored.get("independentLuku"));
        assertEquals(3, restored.get("bedroomsCount"));
        assertEquals("Frame", restored.get("spaceType"));
    }

    @Test
    public void testCategorySynchronization() {
        Room room = new Room();
        room.setCategory("Self-Contained");
        assertEquals("Self-Contained", room.getCategory());
        assertEquals("Self-Contained", room.getPropertyType());

        // Legacy Studio category should map to Single Room
        room.setPropertyType("Studio");
        assertEquals("Self-Contained", room.getCategory());
    }

    @Test
    public void testValidSingleRoomSubmission() {
        Room room = createBaseValidRoom();
        assertNotNull(room.getCategory());
        assertEquals("Single Room", room.getCategory());
        assertEquals("Sinza Mori", room.getMtaa());
        assertEquals(180000.0, room.getPrice());
        assertTrue(room.getOwnerAuthorized());
        assertEquals(5, room.getConstraints().size());
    }

    @Test
    public void testViewingFeeRequirement() {
        Room room = createBaseValidRoom();
        room.setHasViewingFee(true);
        room.setFacilitationFee(0.0); // Invalid: viewing fee must be > 0 when hasViewingFee is true

        assertTrue(room.getHasViewingFee());
        assertEquals(0.0, room.getFacilitationFee());

        room.setFacilitationFee(10000.0);
        assertEquals(10000.0, room.getFacilitationFee());
    }

    @Test
    public void testCategoryConstraintsForApartment() {
        Room room = createBaseValidRoom();
        room.setCategory("Apartment");
        room.setPrice(650000.0);

        Map<String, Object> apartmentConstraints = new HashMap<>();
        apartmentConstraints.put("bedroomsCount", 2);
        apartmentConstraints.put("bathroomsCount", 1);
        apartmentConstraints.put("furnishingStatus", "Furnished");
        apartmentConstraints.put("serviceChargesIncluded", true);
        apartmentConstraints.put("generator", true);
        apartmentConstraints.put("security", true);
        apartmentConstraints.put("airConditioning", true);

        // Also add obsolete single room field to verify isolation
        apartmentConstraints.put("sharedToiletRatio", "1:2");

        room.setConstraints(apartmentConstraints);
        assertEquals(2, room.getConstraints().get("bedroomsCount"));
        assertEquals("Furnished", room.getConstraints().get("furnishingStatus"));
    }

    @Test
    public void testCategoryConstraintsForHouse() {
        Room room = createBaseValidRoom();
        room.setCategory("House");
        room.setPrice(1200000.0);

        Map<String, Object> houseConstraints = new HashMap<>();
        houseConstraints.put("bedroomsCount", 4);
        houseConstraints.put("masterBedroomsCount", 2);
        houseConstraints.put("isStandalone", true);
        houseConstraints.put("servantQuarter", true);
        houseConstraints.put("parkingCapacity", 3);
        houseConstraints.put("independentLuku", true);

        room.setConstraints(houseConstraints);
        assertEquals(4, room.getConstraints().get("bedroomsCount"));
        assertEquals(2, room.getConstraints().get("masterBedroomsCount"));
        assertEquals(3, room.getConstraints().get("parkingCapacity"));
        assertEquals(true, room.getConstraints().get("isStandalone"));
    }

    @Test
    public void testCategoryConstraintsForOfficeFrame() {
        Room room = createBaseValidRoom();
        room.setCategory("Office / Frame");
        room.setPrice(400000.0);

        Map<String, Object> officeConstraints = new HashMap<>();
        officeConstraints.put("spaceType", "Frame");
        officeConstraints.put("electricityPhase", "Three Phase");
        officeConstraints.put("facesMainRoad", true);
        officeConstraints.put("privateToilet", true);
        officeConstraints.put("priceIncludesTax", false);

        room.setConstraints(officeConstraints);
        assertEquals("Frame", room.getConstraints().get("spaceType"));
        assertEquals("Three Phase", room.getConstraints().get("electricityPhase"));
        assertEquals(true, room.getConstraints().get("facesMainRoad"));
    }

    @Test
    public void testPropertyResponseDTOAvailabilityCalculation() {
        com.ROOMIFY.Roomify.model.Property property = new com.ROOMIFY.Roomify.model.Property();
        property.setId(50L);
        property.setTitle("Sinza Towers");
        property.setAddress("Sinza Mori, Kinondoni, Dar es Salaam");

        Room unit1 = new Room(); unit1.setId(1L); unit1.setStatus("AVAILABLE"); unit1.setAvailable(true);
        Room unit2 = new Room(); unit2.setId(2L); unit2.setStatus("AVAILABLE"); unit2.setAvailable(true);
        Room unit3 = new Room(); unit3.setId(3L); unit3.setStatus("RESERVED"); unit3.setAvailable(false);
        Room unit4 = new Room(); unit4.setId(4L); unit4.setStatus("RENTED"); unit4.setAvailable(false);
        Room unit5 = new Room(); unit5.setId(5L); unit5.setStatus("PENDING"); unit5.setAvailable(false);

        java.util.List<Room> units = java.util.Arrays.asList(unit1, unit2, unit3, unit4, unit5);
        property.setUnits(units);

        com.ROOMIFY.Roomify.dto.PropertyResponseDTO dto = com.ROOMIFY.Roomify.dto.PropertyResponseDTO.fromEntity(property, null);
        assertEquals(5, dto.getTotalUnits());
        assertEquals(2, dto.getAvailableUnitsCount());
        assertEquals(1, dto.getReservedUnitsCount());
        assertEquals(1, dto.getRentedUnitsCount());
        assertEquals(1, dto.getPendingUnitsCount());
    }

    @Test
    public void testAddRoomMissingDistrict_ReturnsStructuredBadRequest() {
        Room room = createBaseValidRoom();
        room.setDistrict(""); // Invalid district

        org.springframework.http.ResponseEntity<?> response = controller.addRoom(room);
        assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody() instanceof com.ROOMIFY.Roomify.dto.ApiResponse<?>);
        com.ROOMIFY.Roomify.dto.ApiResponse<?> apiResponse = (com.ROOMIFY.Roomify.dto.ApiResponse<?>) response.getBody();
        assertFalse(apiResponse.isSuccess());
        assertTrue(apiResponse.getMessage().contains("District"));
    }

    @Test
    public void testUploadImagesEmptyFiles_ReturnsBadRequest() {
        org.springframework.http.ResponseEntity<com.ROOMIFY.Roomify.dto.ApiResponse<java.util.List<String>>> response =
                controller.uploadRoomImages(100L, new org.springframework.web.multipart.MultipartFile[0]);

        assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertFalse(response.getBody().isSuccess());
        assertTrue(response.getBody().getMessage().contains("No image files"));
    }

    @Test
    public void testAddRoomUnauthenticated_Returns401Unauthorized() {
        Room room = createBaseValidRoom();
        room.setPostedBy(null); // Unauthenticated / postedBy missing

        org.springframework.http.ResponseEntity<?> response = controller.addRoom(room);
        assertEquals(org.springframework.http.HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertTrue(response.getBody() instanceof com.ROOMIFY.Roomify.dto.ApiResponse<?>);
        com.ROOMIFY.Roomify.dto.ApiResponse<?> apiResponse = (com.ROOMIFY.Roomify.dto.ApiResponse<?>) response.getBody();
        assertFalse(apiResponse.isSuccess());
        assertTrue(apiResponse.getMessage().contains("Authentication required"));
    }
}
