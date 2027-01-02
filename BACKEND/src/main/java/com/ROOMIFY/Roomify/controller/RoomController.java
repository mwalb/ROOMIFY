package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.repository.RoomRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.FCMService;
import com.ROOMIFY.Roomify.service.AuditService;
import com.ROOMIFY.Roomify.service.RoomNotifier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import com.ROOMIFY.Roomify.model.Property;
import com.ROOMIFY.Roomify.model.VerificationStatus;
import com.ROOMIFY.Roomify.repository.PropertyRepository;
import com.ROOMIFY.Roomify.dto.RoomMapMarkerDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private static final Logger log = LoggerFactory.getLogger(RoomController.class);

    @Autowired
    private RoomRepository repo;

    @Autowired
    private NotificationController notificationController;

    @Autowired
    private RoomNotifier notifier;

    @Autowired
    private AuditService auditService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private com.ROOMIFY.Roomify.service.CurrentUserService currentUserService;

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private com.ROOMIFY.Roomify.service.NotificationService notificationService;

    @Autowired
    private com.ROOMIFY.Roomify.service.MediaStorageService mediaStorageService;

    @Value("${file.upload.dir:uploads}")
    private String uploadDir;

    private Path getUploadBasePath() {
        Path path = Paths.get(uploadDir).toAbsolutePath().normalize();
        if (!Files.exists(path) && Files.exists(Paths.get("BACKEND", uploadDir))) {
            return Paths.get("BACKEND", uploadDir).toAbsolutePath().normalize();
        }
        return path;
    }

    private User getAuthenticatedUser() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                String email = auth.getName();
                if (email != null && !email.isBlank()) {
                    return userRepository.findByEmailIgnoreCase(email)
                            .orElseGet(() -> userRepository.findByEmail(email).orElse(null));
                }
            }
        } catch (Exception e) {
            log.warn("Error resolving authenticated user", e);
        }
        return null;
    }

    private boolean isAdminRole(User user) {
        return user != null && (UserRole.ADMIN.equals(user.getRole()) || UserRole.SUPER_ADMIN.equals(user.getRole()));
    }

    private boolean canManageRoomMedia(Room room, User currentUser) {
        if (currentUser == null || room == null) {
            return false;
        }
        if (isAdminRole(currentUser)) {
            return true;
        }
        if (room.getPostedBy() != null && room.getPostedBy().equals(currentUser.getId())) {
            return true;
        }
        if (room.getDalaliId() != null && room.getDalaliId().equals(currentUser.getId())) {
            return true;
        }
        if (room.getPropertyId() != null) {
            Property prop = propertyRepository.findById(room.getPropertyId()).orElse(null);
            if (prop != null && prop.getOwnerId() != null && prop.getOwnerId().equals(currentUser.getId())) {
                return true;
            }
        }
        return false;
    }

    private boolean isInactiveOrUnpublishedStatus(String status) {
        if (status == null) return false;
        String norm = status.trim().toUpperCase(Locale.ROOT);
        return "DRAFT".equals(norm) || "REJECTED".equals(norm) || "SUSPENDED".equals(norm);
    }

    private Map<Long, Property> loadParentProperties(Collection<Room> rooms) {
        if (rooms == null || rooms.isEmpty()) return Collections.emptyMap();
        Set<Long> propIds = rooms.stream()
                .map(Room::getPropertyId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (propIds.isEmpty()) return Collections.emptyMap();
        Map<Long, Property> map = new HashMap<>();
        for (Property p : propertyRepository.findAllById(propIds)) {
            map.put(p.getId(), p);
        }
        return map;
    }

    private boolean isPubliclyVisible(Room room, Map<Long, Property> propertyCache) {
        if (room == null) return false;
        if (room.getVerificationStatus() != VerificationStatus.VERIFIED) return false;
        if (isInactiveOrUnpublishedStatus(room.getStatus())) return false;
        if (room.getPropertyId() != null) {
            Property prop = propertyCache != null
                    ? propertyCache.get(room.getPropertyId())
                    : propertyRepository.findById(room.getPropertyId()).orElse(null);
            if (prop != null && isInactiveOrUnpublishedStatus(prop.getStatus())) {
                return false;
            }
        }
        return true;
    }

    private boolean canViewRoom(Room room, User user, Map<Long, Property> propertyCache) {
        if (room == null) return false;
        if (isAdminRole(user)) return true;
        if (user != null) {
            if (UserRole.OWNER.equals(user.getRole())) {
                if (room.getPostedBy() != null && room.getPostedBy().equals(user.getId())) {
                    return true;
                }
                if (room.getPropertyId() != null) {
                    Property prop = propertyCache != null
                            ? propertyCache.get(room.getPropertyId())
                            : propertyRepository.findById(room.getPropertyId()).orElse(null);
                    if (prop != null && prop.getOwnerId() != null && prop.getOwnerId().equals(user.getId())) {
                        return true;
                    }
                }
                return false;
            }
            if (UserRole.DALALI.equals(user.getRole())) {
                boolean isMyDalali = room.getDalaliId() != null && room.getDalaliId().equals(user.getId());
                boolean isMyPosted = room.getPostedBy() != null && room.getPostedBy().equals(user.getId());
                return isMyDalali || isMyPosted;
            }
        }
        return isPubliclyVisible(room, propertyCache);
    }

    private void hydrateBuildingMedia(Room room, Property prop) {
        if (room == null || prop == null) return;
        List<String> buildingImages = prop.getImages();
        if (buildingImages != null && !buildingImages.isEmpty()) {
            LinkedHashSet<String> merged = new LinkedHashSet<>(buildingImages);
            if (room.getImages() != null) {
                merged.addAll(room.getImages());
            }
            List<String> mergedList = new ArrayList<>(merged);
            room.setImages(mergedList);
            room.setImageCount(mergedList.size());
        }
        if (prop.getVideoUrl() != null && !prop.getVideoUrl().isBlank()
                && (room.getVideoUrl() == null || room.getVideoUrl().isBlank())) {
            room.setVideoUrl(prop.getVideoUrl());
            room.setHasVideo(true);
        }
        if (prop.getContractUrl() != null && !prop.getContractUrl().isBlank()
                && (room.getContractUrl() == null || room.getContractUrl().isBlank())) {
            room.setContractUrl(prop.getContractUrl());
            room.setHasContract(true);
        }
    }

    private void hydrateBuildingMedia(List<Room> rooms, Map<Long, Property> propertyCache) {
        if (rooms == null || rooms.isEmpty()) return;
        Map<Long, Property> cache = propertyCache != null ? propertyCache : loadParentProperties(rooms);
        for (Room r : rooms) {
            if (r.getPropertyId() != null) {
                hydrateBuildingMedia(r, cache.get(r.getPropertyId()));
            }
        }
    }

    // ==================== EXISTING ENDPOINTS ====================

    // Create a new room
    @PostMapping
    @Transactional
    public ResponseEntity<?> addRoom(@RequestBody Room room) {
        try {
            log.debug("Received room creation request");

            if (room == null) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Room request payload cannot be null"));
            }

            // Verify authentication & postedBy
            User currentUser = getAuthenticatedUser();
            if (room.getPostedBy() == null || room.getPostedBy() == 0L) {
                if (currentUser != null) {
                    room.setPostedBy(currentUser.getId());
                } else {
                    log.warn("Room creation rejected: authentication required / postedBy is missing");
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(new ApiResponse<>(false, null, "Authentication required to publish property."));
                }
            } else if (currentUser != null && !currentUser.getId().equals(room.getPostedBy()) && !currentUserService.isAdmin(currentUser)) {
                log.warn("Room creation rejected: user {} attempted to post for user {}", currentUser.getId(), room.getPostedBy());
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You cannot publish properties on behalf of another user."));
            }

            // Set default values & timestamps
            LocalDateTime now = LocalDateTime.now();
            if (room.getCreatedAt() == null) room.setCreatedAt(now);
            if (room.getUpdatedAt() == null) room.setUpdatedAt(now);
            if (room.getStatus() == null || room.getStatus().isBlank()) room.setStatus("AVAILABLE");
            room.setAvailable("AVAILABLE".equalsIgnoreCase(room.getStatus()));

            if (room.getRoomsCount() <= 0) room.setRoomsCount(1);
            if (room.getBathroomsCount() <= 0) room.setBathroomsCount(1);
            if (room.getAmenities() == null) room.setAmenities(new ArrayList<>());
            if (room.getRules() == null) room.setRules(new ArrayList<>());
            if (room.getImages() == null) room.setImages(new ArrayList<>());

            if (room.getImageCount() == 0 && room.getImages() != null) {
                room.setImageCount(room.getImages().size());
            }

            // Obey 3NF: Synchronize poster contact details from User entity
            if (room.getPostedBy() != null && userRepository != null) {
                userRepository.findById(room.getPostedBy()).ifPresent(user -> {
                    if (room.getOwnerName() == null || room.getOwnerName().isBlank()) {
                        room.setOwnerName(user.getName());
                    }
                    if (room.getContactPhone() == null || room.getContactPhone().isBlank()) {
                        room.setContactPhone(user.getPhone());
                    }
                    if (room.getContactEmail() == null || room.getContactEmail().isBlank()) {
                        room.setContactEmail(user.getEmail());
                    }
                });
            }

            // Perform complete validation and sanitization for Wizard fields
            String validationError = validateAndSanitizeWizardSubmission(room);
            if (validationError != null) {
                log.warn("Room validation failed for user {}: {}", room.getPostedBy(), validationError);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiResponse<>(false, null, validationError));
            }

            if (room.getTitle() == null || room.getTitle().isBlank()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiResponse<>(false, null, "Property title is required."));
            }
            if (room.getContactPhone() == null || room.getContactPhone().isBlank()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiResponse<>(false, null, "Contact phone number is required."));
            }

            log.debug("Attempting to save room for user {}", room.getPostedBy());
            Room saved = repo.saveAndFlush(room);

            if (saved == null || saved.getId() == null) {
                log.error("Room save failed: database flush returned null ID for user {}", room.getPostedBy());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ApiResponse<>(false, null, "Database failed to generate ID for saved property."));
            }

            log.info("Room saved successfully with ID {}", saved.getId());
            try {
                if ("AVAILABLE".equalsIgnoreCase(saved.getStatus()) || saved.isAvailable()) {
                    notificationService.notifyNearbyRoomPosted(saved);
                }
            } catch (Exception notifEx) {
                log.warn("Nearby room notification failed for room {}: {}", saved.getId(), notifEx.getMessage());
            }
            return ResponseEntity.ok(saved);

        } catch (Exception e) {
            Throwable rootCause = e;
            while (rootCause.getCause() != null && rootCause.getCause() != rootCause) {
                rootCause = rootCause.getCause();
            }
            log.error("Error saving room for user {} (root cause: {})",
                    room != null ? room.getPostedBy() : null, rootCause.getMessage(), e);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error saving property: " + rootCause.getMessage()));
        }
    }

    // Update room
    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<?> updateRoom(@PathVariable Long id, @RequestBody Room roomDetails) {
        try {
            Room room = repo.findById(id).orElse(null);
            if (room == null) return ResponseEntity.notFound().build();

            // Strict Ownership Verification
            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to edit properties."));
            }

            boolean isOwner = room.getPostedBy() != null && room.getPostedBy().equals(currentUser.getId());
            boolean isDalali = room.getDalaliId() != null && room.getDalaliId().equals(currentUser.getId());
            boolean isAdmin = isAdminRole(currentUser);

            if (!isOwner && !isDalali && !isAdmin) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to edit this property."));
            }

            room.setTitle(roomDetails.getTitle());
            room.setDescription(roomDetails.getDescription());
            room.setPrice(roomDetails.getPrice());
            room.setLatitude(roomDetails.getLatitude());
            room.setLongitude(roomDetails.getLongitude());
            room.setAddress(roomDetails.getAddress());
            room.setPropertyType(roomDetails.getPropertyType());

            // Obey 3NF: If poster is linked to User, update from User or sync back
            if (room.getPostedBy() != null) {
                userRepository.findById(room.getPostedBy()).ifPresent(user -> {
                    if (roomDetails.getContactPhone() == null || roomDetails.getContactPhone().isBlank()) {
                        room.setContactPhone(user.getPhone());
                    } else {
                        room.setContactPhone(roomDetails.getContactPhone());
                    }
                    if (roomDetails.getContactEmail() == null || roomDetails.getContactEmail().isBlank()) {
                        room.setContactEmail(user.getEmail());
                    } else {
                        room.setContactEmail(roomDetails.getContactEmail());
                    }
                    if (roomDetails.getOwnerName() == null || roomDetails.getOwnerName().isBlank()) {
                        room.setOwnerName(user.getName());
                    } else {
                        room.setOwnerName(roomDetails.getOwnerName());
                    }
                });
            } else {
                room.setContactPhone(roomDetails.getContactPhone());
                room.setContactEmail(roomDetails.getContactEmail());
                room.setOwnerName(roomDetails.getOwnerName());
            }

            room.setAmenities(roomDetails.getAmenities());
            room.setRules(roomDetails.getRules());
            room.setRoomsCount(roomDetails.getRoomsCount());
            room.setBathroomsCount(roomDetails.getBathroomsCount());
            room.setArea(roomDetails.getArea());
            room.setAvailable(roomDetails.isAvailable());
            if (roomDetails.getVideoUrl() != null) {
                room.setVideoUrl(roomDetails.getVideoUrl());
                room.setHasVideo(roomDetails.isHasVideo() || !roomDetails.getVideoUrl().isBlank());
            }
            if (roomDetails.getContractUrl() != null) {
                room.setContractUrl(roomDetails.getContractUrl());
                room.setHasContract(roomDetails.isHasContract() || !roomDetails.getContractUrl().isBlank());
            }
            if (roomDetails.getImages() != null) {
                room.setImages(roomDetails.getImages());
                room.setImageCount(roomDetails.getImages().size());
            }
            if (roomDetails.getStatus() != null && !roomDetails.getStatus().isBlank()) {
                room.setStatus(roomDetails.getStatus());
            }
            room.setUpdatedAt(LocalDateTime.now());

            if (roomDetails.getCategory() != null) room.setCategory(roomDetails.getCategory());
            if (roomDetails.getRegion() != null) room.setRegion(roomDetails.getRegion());
            if (roomDetails.getDistrict() != null) room.setDistrict(roomDetails.getDistrict());
            if (roomDetails.getMtaa() != null) room.setMtaa(roomDetails.getMtaa());
            if (roomDetails.getDistanceFromRoad() != null) room.setDistanceFromRoad(roomDetails.getDistanceFromRoad());
            if (roomDetails.getHasViewingFee() != null) room.setHasViewingFee(roomDetails.getHasViewingFee());
            if (roomDetails.getOwnerAuthorized() != null) room.setOwnerAuthorized(roomDetails.getOwnerAuthorized());
            if (roomDetails.getConstraints() != null && !roomDetails.getConstraints().isEmpty()) {
                room.setConstraints(roomDetails.getConstraints());
            }

            // Update commission if needed
            if (room.getDalaliId() != null && room.getCommissionRate() > 0) {
                room.calculateCommission();
            }

            Room updated = repo.save(room);
            notifier.notifyRoomUpdate(updated);

            if ("AVAILABLE".equalsIgnoreCase(updated.getStatus()) && updated.isAvailable()) {
                try {
                    notificationService.notifyRoomAvailable(updated);
                } catch (Exception notifEx) {
                    log.warn("Failed to notify room subscribers for room {}: {}", updated.getId(), notifEx.getMessage());
                }
            }
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            log.error("Error updating room {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error updating room: " + e.getMessage()));
        }
    }

    private String validateAndSanitizeWizardSubmission(Room room) {
        if (room == null) {
            return "Property submission cannot be null.";
        }

        // 1. Resolve and normalize category
        String rawCategory = room.getCategory();
        if (rawCategory == null || rawCategory.isBlank()) {
            rawCategory = room.getPropertyType();
        }
        if (rawCategory == null || rawCategory.isBlank() || "Studio".equalsIgnoreCase(rawCategory.trim())) {
            rawCategory = "Single Room";
        }

        String category;
        String catLower = rawCategory.trim().toLowerCase();
        if (catLower.contains("single")) {
            category = "Single Room";
        } else if (catLower.contains("self-contained") || catLower.contains("self contained") || catLower.contains("master")) {
            category = "Self-Contained";
        } else if (catLower.contains("sitting") || catLower.contains("sebule")) {
            category = "Room & Sitting Room";
        } else if (catLower.contains("apartment") || catLower.contains("fleti") || catLower.contains("ghorofa")) {
            category = "Apartment";
        } else if (catLower.contains("house") || catLower.contains("nyumba")) {
            category = "House";
        } else if (catLower.contains("office") || catLower.contains("frame") || catLower.contains("fremu") || catLower.contains("godown")) {
            category = "Office / Frame";
        } else {
            return "Invalid property category: " + rawCategory + ". Allowed: Single Room, Self-Contained, Room & Sitting Room, Apartment, House, Office / Frame.";
        }
        room.setCategory(category);
        room.setPropertyType(category);

        // 2. Location Information (Derived cleanly from map-pinned address & coordinates)
        String rawAddress = room.getAddress() != null ? room.getAddress().trim() : "";
        if ("No location selected".equalsIgnoreCase(rawAddress)) {
            rawAddress = "";
        }
        List<String> addressParts = new ArrayList<>();
        if (!rawAddress.isBlank()) {
            for (String seg : rawAddress.split(",")) {
                String t = seg.trim();
                if (!t.isBlank() && !"Tanzania".equalsIgnoreCase(t)) {
                    addressParts.add(t);
                }
            }
        }
        if (room.getMtaa() == null || room.getMtaa().isBlank()) {
            room.setMtaa(!addressParts.isEmpty() ? addressParts.get(0)
                    : (!rawAddress.isBlank() ? rawAddress : "Dar es Salaam"));
        }
        if (room.getDistrict() == null || room.getDistrict().isBlank()) {
            room.setDistrict(addressParts.size() >= 2 ? addressParts.get(1) : "Kinondoni");
        }
        if (room.getRegion() == null || room.getRegion().isBlank()) {
            room.setRegion(addressParts.size() >= 3 ? addressParts.get(addressParts.size() - 1)
                    : (addressParts.size() >= 2 ? addressParts.get(1) : "Dar es Salaam"));
        }
        room.setRegion(room.getRegion().trim());
        room.setDistrict(room.getDistrict().trim());
        room.setMtaa(room.getMtaa().trim());

        // Address synchronization if empty or placeholder
        if (rawAddress.isBlank()) {
            room.setAddress(room.getMtaa() + ", " + room.getDistrict() + ", " + room.getRegion());
        } else {
            room.setAddress(rawAddress);
        }

        // 3. Accessibility (distance from nearest/main road in meters)
        if (room.getDistanceFromRoad() == null) {
            room.setDistanceFromRoad(0.0);
        } else if (room.getDistanceFromRoad() < 0) {
            return "Distance from main road cannot be negative.";
        }

        // 4. Rental Information (Monthly rent)
        if (room.getPrice() <= 0) {
            return "Monthly rental amount (Kodi ya mwezi) must be greater than zero.";
        }

        // 5. Advance Payment Duration
        if (room.getRentAdvanceMonths() == null || room.getRentAdvanceMonths() <= 0) {
            room.setRentAdvanceMonths(6);
        } else if (room.getRentAdvanceMonths() != 1 && room.getRentAdvanceMonths() != 3 &&
                   room.getRentAdvanceMonths() != 6 && room.getRentAdvanceMonths() != 12) {
            return "Advance payment duration must be 1, 3, 6, or 12 months.";
        }

        // 6. Dalali Viewing Fee
        if (Boolean.TRUE.equals(room.getHasViewingFee())) {
            if (room.getFacilitationFee() == null || room.getFacilitationFee() <= 0) {
                return "Viewing fee amount must be specified and greater than zero when viewing fee is required.";
            }
        } else {
            room.setHasViewingFee(false);
            room.setFacilitationFee(0.0);
        }

        // 7. Owner Authorization Confirmation
        if (!Boolean.TRUE.equals(room.getOwnerAuthorized())) {
            return "Owner authorization declaration is required to publish this property.";
        }

        // Auto-generate title if missing
        if (room.getTitle() == null || room.getTitle().isBlank()) {
            room.setTitle(category + " in " + room.getMtaa() + ", " + room.getDistrict());
        }

        // 8. Validate and sanitize category constraints
        Map<String, Object> inputConstraints = room.getConstraints();
        Map<String, Object> sanitizedConstraints = new HashMap<>();

        switch (category) {
            case "Single Room": {
                Object sharedToiletRatio = inputConstraints.get("sharedToiletRatio");
                if (sharedToiletRatio == null || sharedToiletRatio.toString().isBlank()) {
                    return "Shared toilet ratio is required for Single Room.";
                }
                sanitizedConstraints.put("sharedToiletRatio", sharedToiletRatio.toString());

                Object electricity = inputConstraints.get("electricityArrangement");
                if (electricity == null || electricity.toString().isBlank()) {
                    return "Electricity arrangement (Shared LUKU or Sub-meter) is required for Single Room.";
                }
                sanitizedConstraints.put("electricityArrangement", electricity.toString());

                Object waterSource = inputConstraints.get("waterSource");
                if (waterSource == null || waterSource.toString().isBlank()) {
                    return "Water source is required for Single Room.";
                }
                sanitizedConstraints.put("waterSource", waterSource.toString());

                Object gateCurfew = inputConstraints.get("gateCurfew");
                if (gateCurfew == null || gateCurfew.toString().isBlank()) {
                    return "Gate curfew information is required for Single Room.";
                }
                sanitizedConstraints.put("gateCurfew", gateCurfew.toString());

                Object landlord = inputConstraints.get("landlordOnPremises");
                if (landlord == null) {
                    return "Landlord on-site status is required for Single Room.";
                }
                sanitizedConstraints.put("landlordOnPremises", parseBoolean(landlord));

                room.setRoomsCount(1);
                room.setBathroomsCount(0);
                break;
            }

            case "Self-Contained": {
                if (inputConstraints.get("independentLuku") == null) return "Independent LUKU status is required for Self-Contained.";
                if (inputConstraints.get("tilesAndGypsum") == null) return "Tiles and gypsum availability is required for Self-Contained.";
                if (inputConstraints.get("wardrobe") == null) return "Wardrobe availability is required for Self-Contained.";
                if (inputConstraints.get("waterBackup") == null) return "Water backup availability is required for Self-Contained.";
                if (inputConstraints.get("isFenced") == null) return "Fenced status is required for Self-Contained.";
                if (inputConstraints.get("parkingAvailable") == null) return "Parking availability is required for Self-Contained.";

                sanitizedConstraints.put("independentLuku", parseBoolean(inputConstraints.get("independentLuku")));
                sanitizedConstraints.put("tilesAndGypsum", parseBoolean(inputConstraints.get("tilesAndGypsum")));
                sanitizedConstraints.put("wardrobe", parseBoolean(inputConstraints.get("wardrobe")));
                sanitizedConstraints.put("waterBackup", parseBoolean(inputConstraints.get("waterBackup")));
                sanitizedConstraints.put("isFenced", parseBoolean(inputConstraints.get("isFenced")));
                sanitizedConstraints.put("parkingAvailable", parseBoolean(inputConstraints.get("parkingAvailable")));

                room.setRoomsCount(1);
                room.setBathroomsCount(1);
                break;
            }

            case "Room & Sitting Room": {
                if (inputConstraints.get("independentLuku") == null) return "Independent LUKU status is required for Room & Sitting Room.";
                if (inputConstraints.get("separateKitchen") == null) return "Separate kitchen status is required for Room & Sitting Room.";
                if (inputConstraints.get("toiletsCount") == null) return "Number of toilets is required for Room & Sitting Room.";
                int toilets = parseInt(inputConstraints.get("toiletsCount"), -1);
                if (toilets < 1) return "Number of toilets must be at least 1.";
                if (inputConstraints.get("isFenced") == null) return "Fenced status is required for Room & Sitting Room.";
                if (inputConstraints.get("parkingAvailable") == null) return "Parking availability is required for Room & Sitting Room.";

                sanitizedConstraints.put("independentLuku", parseBoolean(inputConstraints.get("independentLuku")));
                sanitizedConstraints.put("separateKitchen", parseBoolean(inputConstraints.get("separateKitchen")));
                sanitizedConstraints.put("toiletsCount", toilets);
                sanitizedConstraints.put("isFenced", parseBoolean(inputConstraints.get("isFenced")));
                sanitizedConstraints.put("parkingAvailable", parseBoolean(inputConstraints.get("parkingAvailable")));

                room.setRoomsCount(2);
                room.setBathroomsCount(toilets);
                break;
            }

            case "Apartment": {
                if (inputConstraints.get("bedroomsCount") == null) return "Number of bedrooms is required for Apartment.";
                int bedrooms = parseInt(inputConstraints.get("bedroomsCount"), -1);
                if (bedrooms < 1) return "Bedrooms count must be at least 1 for Apartment.";

                if (inputConstraints.get("bathroomsCount") == null) return "Number of bathrooms is required for Apartment.";
                int bathrooms = parseInt(inputConstraints.get("bathroomsCount"), -1);
                if (bathrooms < 1) return "Bathrooms count must be at least 1 for Apartment.";

                Object furnishing = inputConstraints.get("furnishingStatus");
                if (furnishing == null || furnishing.toString().isBlank()) return "Furnishing status is required for Apartment.";

                if (inputConstraints.get("serviceChargesIncluded") == null) return "Service charges status is required for Apartment.";
                if (inputConstraints.get("generator") == null) return "Generator availability is required for Apartment.";
                if (inputConstraints.get("security") == null) return "Security availability is required for Apartment.";
                if (inputConstraints.get("airConditioning") == null) return "Air-conditioning availability is required for Apartment.";

                sanitizedConstraints.put("bedroomsCount", bedrooms);
                sanitizedConstraints.put("bathroomsCount", bathrooms);
                sanitizedConstraints.put("furnishingStatus", furnishing.toString());
                sanitizedConstraints.put("serviceChargesIncluded", parseBoolean(inputConstraints.get("serviceChargesIncluded")));
                sanitizedConstraints.put("generator", parseBoolean(inputConstraints.get("generator")));
                sanitizedConstraints.put("security", parseBoolean(inputConstraints.get("security")));
                sanitizedConstraints.put("airConditioning", parseBoolean(inputConstraints.get("airConditioning")));

                room.setRoomsCount(bedrooms);
                room.setBathroomsCount(bathrooms);
                break;
            }

            case "House": {
                if (inputConstraints.get("bedroomsCount") == null) return "Number of bedrooms is required for House.";
                int bedrooms = parseInt(inputConstraints.get("bedroomsCount"), -1);
                if (bedrooms < 1) return "Bedrooms count must be at least 1 for House.";

                if (inputConstraints.get("masterBedroomsCount") == null) return "Number of master bedrooms is required for House.";
                int masterBedrooms = parseInt(inputConstraints.get("masterBedroomsCount"), -1);
                if (masterBedrooms < 0) return "Master bedrooms count cannot be negative.";
                if (masterBedrooms > bedrooms) return "Master bedrooms cannot exceed total bedrooms.";

                if (inputConstraints.get("isStandalone") == null) return "Standalone status is required for House.";
                if (inputConstraints.get("servantQuarter") == null) return "Servant quarter availability is required for House.";

                if (inputConstraints.get("parkingCapacity") == null) return "Parking capacity is required for House.";
                int parking = parseInt(inputConstraints.get("parkingCapacity"), -1);
                if (parking < 0) return "Parking capacity cannot be negative.";

                if (inputConstraints.get("independentLuku") == null) return "Independent LUKU status is required for House.";

                sanitizedConstraints.put("bedroomsCount", bedrooms);
                sanitizedConstraints.put("masterBedroomsCount", masterBedrooms);
                sanitizedConstraints.put("isStandalone", parseBoolean(inputConstraints.get("isStandalone")));
                sanitizedConstraints.put("servantQuarter", parseBoolean(inputConstraints.get("servantQuarter")));
                sanitizedConstraints.put("parkingCapacity", parking);
                sanitizedConstraints.put("independentLuku", parseBoolean(inputConstraints.get("independentLuku")));

                room.setRoomsCount(bedrooms);
                room.setBathroomsCount(Math.max(1, masterBedrooms));
                break;
            }

            case "Office / Frame": {
                Object spaceType = inputConstraints.get("spaceType");
                if (spaceType == null || spaceType.toString().isBlank()) return "Space type (Frame, Office, Godown) is required.";

                Object phase = inputConstraints.get("electricityPhase");
                if (phase == null || phase.toString().isBlank()) return "Electricity phase (Single Phase or Three Phase) is required.";

                if (inputConstraints.get("facesMainRoad") == null) return "Road frontage status is required for Office / Frame.";
                if (inputConstraints.get("privateToilet") == null) return "Private toilet availability is required for Office / Frame.";
                if (inputConstraints.get("priceIncludesTax") == null) return "Tax inclusion status is required for Office / Frame.";

                sanitizedConstraints.put("spaceType", spaceType.toString());
                sanitizedConstraints.put("electricityPhase", phase.toString());
                sanitizedConstraints.put("facesMainRoad", parseBoolean(inputConstraints.get("facesMainRoad")));
                sanitizedConstraints.put("privateToilet", parseBoolean(inputConstraints.get("privateToilet")));
                sanitizedConstraints.put("priceIncludesTax", parseBoolean(inputConstraints.get("priceIncludesTax")));

                room.setRoomsCount(1);
                room.setBathroomsCount(parseBoolean(inputConstraints.get("privateToilet")) ? 1 : 0);
                break;
            }
        }

        room.setConstraints(sanitizedConstraints);
        return null;
    }

    private boolean parseBoolean(Object val) {
        if (val instanceof Boolean) return (Boolean) val;
        if (val != null) {
            String s = val.toString().trim().toLowerCase();
            return "true".equals(s) || "1".equals(s) || "yes".equals(s);
        }
        return false;
    }

    private int parseInt(Object val, int defaultVal) {
        if (val instanceof Number) return ((Number) val).intValue();
        if (val != null) {
            try {
                return Integer.parseInt(val.toString().trim());
            } catch (NumberFormatException e) {
                log.debug("Invalid integer value '{}', using default {}", val, defaultVal);
            }
        }
        return defaultVal;
    }


    // Delete room
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> deleteRoom(@PathVariable Long id) {
        try {
            Room room = repo.findById(id).orElse(null);
            if (room == null) return ResponseEntity.notFound().build();

            // Strict Ownership Verification
            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to delete properties."));
            }

            boolean isOwner = room.getPostedBy() != null && room.getPostedBy().equals(currentUser.getId());
            boolean isDalali = room.getDalaliId() != null && room.getDalaliId().equals(currentUser.getId());
            boolean isAdmin = isAdminRole(currentUser);

            if (!isOwner && !isDalali && !isAdmin) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to delete this property."));
            }

            repo.deleteById(id);
            notifier.notifyRoomUpdate(room);
            return ResponseEntity.ok("Deleted");
        } catch (Exception e) {
            log.error("Error deleting room {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error deleting room");
        }
    }

    // ==================== FIXED METHODS ====================

    // Get room by ID - STRICT ROLE-BASED & VISIBILITY ACCESS CONTROL
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getRoomById(@PathVariable Long id) {
        try {
            Room room = repo.findById(id).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Room not found"));
            }

            User user = getAuthenticatedUser();
            Map<Long, Property> propCache = loadParentProperties(List.of(room));
            if (!canViewRoom(room, user, propCache)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to view this property."));
            }

            hydrateBuildingMedia(room, room.getPropertyId() != null ? propCache.get(room.getPropertyId()) : null);

            // Increment view count
            try {
                repo.incrementViewCount(id);
            } catch (Exception e) {
                log.warn("Failed to increment view count for room {}: {}", id, e.getMessage());
            }

            return ResponseEntity.ok(room);

        } catch (Exception e) {
            log.error("Error getting room {}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    @PostMapping("/{id}/track")
    public ResponseEntity<ApiResponse<Void>> trackEvent(
            @PathVariable Long id,
            @RequestParam String event) {
        try {
            Room room = repo.findById(id).orElse(null);
            if (room != null) {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                String actor = (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) ? auth.getName() : "ANONYMOUS";
                auditService.log("ROOM_ENGAGEMENT_" + event.toUpperCase(), "Room", id.toString(), "Action: " + event + " by " + actor + " for property owner: " + room.getPostedBy());
            }
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Tracked " + event));
        } catch (Exception e) {
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Event tracking non-blocking"));
        }
    }


    // Get all rooms - ROLE-BASED LISTING FOR EXPLORE/MAP
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAllRooms() {
        try {
            User user = getAuthenticatedUser();
            List<Room> candidateVerified = repo.findByVerificationStatus(VerificationStatus.VERIFIED);
            final Map<Long, Property> verifiedPropCache = loadParentProperties(candidateVerified);
            Map<Long, Property> propCache = verifiedPropCache;

            List<Room> rooms;
            if (user != null) {
                if (isAdminRole(user)) {
                    rooms = new ArrayList<>(repo.findAll());
                    propCache = loadParentProperties(rooms);
                } else if (UserRole.OWNER.equals(user.getRole())) {
                    List<Room> myRooms = repo.findByPostedBy(user.getId());
                    Map<Long, Property> ownPropCache = loadParentProperties(myRooms);
                    propCache = new HashMap<>(verifiedPropCache);
                    propCache.putAll(ownPropCache);
                    Set<Long> seenIds = new HashSet<>();
                    rooms = new ArrayList<>();
                    for (Room r : myRooms) {
                        if (r.getId() != null && seenIds.add(r.getId())) rooms.add(r);
                    }
                    for (Room r : candidateVerified) {
                        if (r.getId() != null && isPubliclyVisible(r, propCache) && seenIds.add(r.getId())) rooms.add(r);
                    }
                } else if (UserRole.DALALI.equals(user.getRole())) {
                    List<Room> myRooms = repo.findByDalaliIdOrPostedBy(user.getId(), user.getId());
                    Map<Long, Property> dalaliPropCache = loadParentProperties(myRooms);
                    propCache = new HashMap<>(verifiedPropCache);
                    propCache.putAll(dalaliPropCache);
                    Set<Long> seenIds = new HashSet<>();
                    rooms = new ArrayList<>();
                    for (Room r : myRooms) {
                        if (r.getId() != null && seenIds.add(r.getId())) rooms.add(r);
                    }
                    for (Room r : candidateVerified) {
                        if (r.getId() != null && isPubliclyVisible(r, propCache) && seenIds.add(r.getId())) rooms.add(r);
                    }
                } else {
                    rooms = candidateVerified.stream()
                            .filter(r -> isPubliclyVisible(r, verifiedPropCache))
                            .collect(Collectors.toList());
                }
            } else {
                rooms = candidateVerified.stream()
                        .filter(r -> isPubliclyVisible(r, verifiedPropCache))
                        .collect(Collectors.toList());
            }
            hydrateBuildingMedia(rooms, propCache);
            return ResponseEntity.ok(rooms);
        } catch (Exception e) {
            log.error("Error fetching rooms", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // ============================================================
    // SPATIAL VIEWPORT DISCOVERY ENDPOINT
    // ============================================================
    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    @GetMapping("/map")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getMapMarkers(
            @RequestParam(required = false, defaultValue = "-90.0") Double minLat,
            @RequestParam(required = false, defaultValue = "90.0") Double maxLat,
            @RequestParam(required = false, defaultValue = "-180.0") Double minLng,
            @RequestParam(required = false, defaultValue = "180.0") Double maxLng,
            @RequestParam(required = false, defaultValue = "12") Integer zoom,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Double maxBudget,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) Double radiusKm
    ) {
        try {
            double actualMinLat = Math.min(minLat != null ? minLat : -90.0, maxLat != null ? maxLat : 90.0);
            double actualMaxLat = Math.max(minLat != null ? minLat : -90.0, maxLat != null ? maxLat : 90.0);
            double actualMinLng = Math.min(minLng != null ? minLng : -180.0, maxLng != null ? maxLng : 180.0);
            double actualMaxLng = Math.max(minLng != null ? minLng : -180.0, maxLng != null ? maxLng : 180.0);
            int currentZoom = zoom != null ? zoom : 12;

            String cleanCategory = (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) ? category.trim() : null;
            String cleanStatus = (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) ? status.trim() : null;
            Double cleanBudget = (maxBudget != null && maxBudget > 0) ? maxBudget : null;

            List<Room> matchingRooms = repo.findRoomsInViewport(
                    actualMinLat, actualMaxLat, actualMinLng, actualMaxLng,
                    cleanCategory, cleanBudget, cleanStatus, VerificationStatus.VERIFIED
            );
            Map<Long, Property> mapPropCache = loadParentProperties(matchingRooms);
            matchingRooms = matchingRooms.stream()
                    .filter(r -> isPubliclyVisible(r, mapPropCache))
                    .collect(Collectors.toList());

            // Geographic radius filter for Nearby Me
            if (latitude != null && longitude != null && radiusKm != null && radiusKm > 0) {
                matchingRooms = matchingRooms.stream()
                        .filter(r -> r.getLatitude() != 0.0 && r.getLongitude() != 0.0 &&
                                haversineKm(latitude, longitude, r.getLatitude(), r.getLongitude()) <= radiusKm)
                        .collect(Collectors.toList());
            }

            List<RoomMapMarkerDto> markers = new ArrayList<>();

            if (matchingRooms.isEmpty()) {
                return ResponseEntity.ok(markers);
            }

            // STRICT ZOOM THRESHOLDS:
            // Zoom <= 12: Count clusters only. Never render individual price pills.
            // Zoom 13-14: Count clusters and building/complex summary markers. No individual price pills.
            // Zoom >= 15: Individual room/unit price markers and building summary markers.
            if (currentZoom <= 12) {
                // Low / City zoom (<= 12): Count clusters only
                double gridStep = currentZoom <= 9 ? 0.1 : 0.05;
                Map<String, List<Room>> gridMap = new LinkedHashMap<>();

                for (Room r : matchingRooms) {
                    int cellX = (int) Math.floor(r.getLatitude() / gridStep);
                    int cellY = (int) Math.floor(r.getLongitude() / gridStep);
                    String cellKey = "cluster_cell_" + cellX + "_" + cellY;
                    gridMap.computeIfAbsent(cellKey, k -> new ArrayList<>()).add(r);
                }

                for (Map.Entry<String, List<Room>> entry : gridMap.entrySet()) {
                    List<Room> cellRooms = entry.getValue();
                    double avgLat = cellRooms.stream().mapToDouble(Room::getLatitude).average().orElse(0.0);
                    double avgLng = cellRooms.stream().mapToDouble(Room::getLongitude).average().orElse(0.0);
                    double minRent = cellRooms.stream().mapToDouble(Room::getPrice).min().orElse(0.0);
                    List<Long> ids = cellRooms.stream().map(Room::getId).toList();

                    markers.add(RoomMapMarkerDto.builder()
                            .id("cluster_" + entry.getKey())
                            .latitude(avgLat)
                            .longitude(avgLng)
                            .startingRent(minRent)
                            .category("Cluster")
                            .availableUnitCount(cellRooms.size())
                            .markerType("CLUSTER")
                            .title(cellRooms.size() + " Units Available")
                            .address("Area Cluster")
                            .roomIds(ids)
                            .build());
                }
            } else if (currentZoom >= 13 && currentZoom <= 14) {
                // Medium / Area zoom (13-14): Count clusters & building summary markers ONLY. No individual price pills.
                Map<String, List<Room>> groupMap = new LinkedHashMap<>();
                List<Room> looseRooms = new ArrayList<>();

                for (Room r : matchingRooms) {
                    if (r.getPropertyId() != null && r.getPropertyId() > 0) {
                        groupMap.computeIfAbsent("prop_" + r.getPropertyId(), k -> new ArrayList<>()).add(r);
                    } else {
                        looseRooms.add(r);
                    }
                }

                // Add Building summary markers
                for (Map.Entry<String, List<Room>> entry : groupMap.entrySet()) {
                    List<Room> group = entry.getValue();
                    Room first = group.get(0);
                    double minRent = group.stream().mapToDouble(Room::getPrice).min().orElse(0.0);
                    List<Long> ids = group.stream().map(Room::getId).toList();
                    int availCount = (int) group.stream()
                            .filter(r -> "AVAILABLE".equalsIgnoreCase(r.getStatus() != null ? r.getStatus().trim() : "AVAILABLE") && r.isAvailable())
                            .count();
                    int inProcessCount = (int) group.stream()
                            .filter(r -> {
                                String st = r.getStatus() != null ? r.getStatus().trim().toUpperCase() : "";
                                return "PENDING".equals(st) || "IN_PROCESS".equals(st) || "PROCESSING".equals(st) || "PROCESSED".equals(st) || "RESERVED".equals(st);
                            })
                            .count();
                    int rentedCount = Math.max(0, group.size() - availCount - inProcessCount);
                    String buildingStatus = availCount > 0 ? "AVAILABLE" : (inProcessCount > 0 ? "PENDING" : "RENTED");

                    markers.add(RoomMapMarkerDto.builder()
                            .id("building_" + (first.getPropertyId() != null ? first.getPropertyId() : entry.getKey()))
                            .latitude(first.getLatitude())
                            .longitude(first.getLongitude())
                            .startingRent(minRent)
                            .category(first.getPropertyType() != null ? first.getPropertyType() : "Building")
                            .availableUnitCount(availCount)
                            .inProcessUnitCount(inProcessCount)
                            .rentedUnitCount(rentedCount)
                            .status(buildingStatus)
                            .markerType("BUILDING")
                            .title(first.getTitle() != null ? first.getTitle() : "Building Complex")
                            .address(first.getAddress())
                            .buildingId(first.getPropertyId())
                            .roomIds(ids)
                            .build());
                }

                // Group remaining loose rooms into area clusters
                if (!looseRooms.isEmpty()) {
                    double looseStep = 0.015;
                    Map<String, List<Room>> looseGrid = new LinkedHashMap<>();
                    for (Room r : looseRooms) {
                        int cellX = (int) Math.floor(r.getLatitude() / looseStep);
                        int cellY = (int) Math.floor(r.getLongitude() / looseStep);
                        looseGrid.computeIfAbsent("loose_" + cellX + "_" + cellY, k -> new ArrayList<>()).add(r);
                    }
                    for (Map.Entry<String, List<Room>> entry : looseGrid.entrySet()) {
                        List<Room> cellRooms = entry.getValue();
                        double avgLat = cellRooms.stream().mapToDouble(Room::getLatitude).average().orElse(0.0);
                        double avgLng = cellRooms.stream().mapToDouble(Room::getLongitude).average().orElse(0.0);
                        double minRent = cellRooms.stream().mapToDouble(Room::getPrice).min().orElse(0.0);
                        List<Long> ids = cellRooms.stream().map(Room::getId).toList();

                        markers.add(RoomMapMarkerDto.builder()
                                .id("cluster_" + entry.getKey())
                                .latitude(avgLat)
                                .longitude(avgLng)
                                .startingRent(minRent)
                                .category("Cluster")
                                .availableUnitCount(cellRooms.size())
                                .markerType("CLUSTER")
                                .title(cellRooms.size() + " Units Available")
                                .address("Area Cluster")
                                .roomIds(ids)
                                .build());
                    }
                }
            } else {
                // High / Street zoom (>= 15): Individual unit price markers & building markers
                Map<String, List<Room>> groupMap = new LinkedHashMap<>();
                for (Room r : matchingRooms) {
                    String groupKey = r.getPropertyId() != null ? "prop_" + r.getPropertyId() : "room_" + r.getId();
                    groupMap.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(r);
                }

                for (Map.Entry<String, List<Room>> entry : groupMap.entrySet()) {
                    List<Room> group = entry.getValue();
                    Room first = group.get(0);
                    if (group.size() > 1) {
                        double minRent = group.stream().mapToDouble(Room::getPrice).min().orElse(0.0);
                        List<Long> ids = group.stream().map(Room::getId).toList();
                        int availCount = (int) group.stream()
                                .filter(r -> "AVAILABLE".equalsIgnoreCase(r.getStatus() != null ? r.getStatus().trim() : "AVAILABLE") && r.isAvailable())
                                .count();
                        int inProcessCount = (int) group.stream()
                                .filter(r -> {
                                    String st = r.getStatus() != null ? r.getStatus().trim().toUpperCase() : "";
                                    return "PENDING".equals(st) || "IN_PROCESS".equals(st) || "PROCESSING".equals(st) || "PROCESSED".equals(st) || "RESERVED".equals(st);
                                })
                                .count();
                        int rentedCount = Math.max(0, group.size() - availCount - inProcessCount);
                        String buildingStatus = availCount > 0 ? "AVAILABLE" : (inProcessCount > 0 ? "PENDING" : "RENTED");

                        markers.add(RoomMapMarkerDto.builder()
                                .id("building_" + (first.getPropertyId() != null ? first.getPropertyId() : entry.getKey()))
                                .latitude(first.getLatitude())
                                .longitude(first.getLongitude())
                                .startingRent(minRent)
                                .category(first.getPropertyType() != null ? first.getPropertyType() : "Building")
                                .availableUnitCount(availCount)
                                .inProcessUnitCount(inProcessCount)
                                .rentedUnitCount(rentedCount)
                                .status(buildingStatus)
                                .markerType("BUILDING")
                                .title(first.getTitle() != null ? first.getTitle() : "Multi-Unit Property")
                                .address(first.getAddress())
                                .buildingId(first.getPropertyId())
                                .roomIds(ids)
                                .build());
                    } else {
                        String singleStatus = first.getStatus() != null ? first.getStatus().trim().toUpperCase() : "AVAILABLE";
                        int isAvail = ("AVAILABLE".equals(singleStatus) && first.isAvailable()) ? 1 : 0;
                        int isProc = ("PENDING".equals(singleStatus) || "IN_PROCESS".equals(singleStatus) || "PROCESSING".equals(singleStatus) || "PROCESSED".equals(singleStatus) || "RESERVED".equals(singleStatus)) ? 1 : 0;
                        int isRented = (isAvail == 0 && isProc == 0) ? 1 : 0;
                        markers.add(RoomMapMarkerDto.builder()
                                .id("room_" + first.getId())
                                .latitude(first.getLatitude())
                                .longitude(first.getLongitude())
                                .startingRent(first.getPrice())
                                .category(first.getPropertyType() != null ? first.getPropertyType() : "Room")
                                .availableUnitCount(isAvail)
                                .inProcessUnitCount(isProc)
                                .rentedUnitCount(isRented)
                                .status(singleStatus)
                                .markerType("SINGLE")
                                .title(first.getTitle())
                                .address(first.getAddress())
                                .roomId(first.getId())
                                .buildingId(first.getPropertyId())
                                .roomIds(List.of(first.getId()))
                                .build());
                    }
                }
            }

            return ResponseEntity.ok(markers);
        } catch (Exception e) {
            log.error("Error fetching map markers", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error fetching map markers: " + e.getMessage()));
        }
    }

    // ============================================================
    // CLUSTER / BUILDING AREA INSPECTION ENDPOINT
    // ============================================================
    @GetMapping("/map/inspect")
    @Transactional(readOnly = true)
    public ResponseEntity<?> inspectMapCluster(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long roomId,
            @RequestParam(required = false) Double minLat,
            @RequestParam(required = false) Double maxLat,
            @RequestParam(required = false) Double minLng,
            @RequestParam(required = false) Double maxLng,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Double maxBudget,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        try {
            User currentUser = getAuthenticatedUser();
            if (buildingId != null) {
                Property prop = propertyRepository.findById(buildingId).orElse(null);
                Map<Long, Property> propCache = prop != null ? Map.of(prop.getId(), prop) : Collections.emptyMap();
                boolean canManageBuilding = currentUser != null && (isAdminRole(currentUser)
                        || (prop != null && prop.getOwnerId() != null && prop.getOwnerId().equals(currentUser.getId())));
                if (prop != null && isInactiveOrUnpublishedStatus(prop.getStatus()) && !canManageBuilding) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN)
                            .body(new ApiResponse<>(false, null, "Access denied: This building is not publicly visible."));
                }
                List<Room> buildingRooms = repo.findByPropertyId(buildingId).stream()
                        .filter(r -> canManageBuilding || isPubliclyVisible(r, propCache))
                        .collect(Collectors.toList());
                hydrateBuildingMedia(buildingRooms, propCache);
                return ResponseEntity.ok(new ApiResponse<>(true, buildingRooms, "Building units retrieved successfully"));
            }

            if (roomId != null) {
                Room single = repo.findById(roomId).orElse(null);
                if (single == null) {
                    return ResponseEntity.ok(new ApiResponse<>(true, Collections.emptyList(), "Room retrieved successfully"));
                }
                Map<Long, Property> propCache = loadParentProperties(List.of(single));
                if (!canViewRoom(single, currentUser, propCache)) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN)
                            .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to view this property."));
                }
                hydrateBuildingMedia(single, single.getPropertyId() != null ? propCache.get(single.getPropertyId()) : null);
                return ResponseEntity.ok(new ApiResponse<>(true, List.of(single), "Room retrieved successfully"));
            }

            if (minLat != null && maxLat != null && minLng != null && maxLng != null) {
                String cleanCategory = (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) ? category.trim() : null;
                String cleanStatus = (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) ? status.trim() : null;
                Double cleanBudget = (maxBudget != null && maxBudget > 0) ? maxBudget : null;

                List<Room> matching = repo.findRoomsInViewport(
                        minLat, maxLat, minLng, maxLng, cleanCategory, cleanBudget, cleanStatus, VerificationStatus.VERIFIED
                );
                Map<Long, Property> propCache = loadParentProperties(matching);
                matching = matching.stream()
                        .filter(r -> isPubliclyVisible(r, propCache))
                        .collect(Collectors.toList());
                hydrateBuildingMedia(matching, propCache);

                int start = Math.min(page * size, matching.size());
                int end = Math.min(start + size, matching.size());
                List<Room> paged = matching.subList(start, end);

                return ResponseEntity.ok(new ApiResponse<>(true, paged, "Area properties retrieved successfully"));
            }

            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Building ID, Room ID, or valid bounds required"));
        } catch (Exception e) {
            log.error("Error inspecting map cluster", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error inspecting area: " + e.getMessage()));
        }
    }

    // Get properties for currently authenticated user
    @GetMapping("/my-properties")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getMyProperties() {
        try {
            User user = getAuthenticatedUser();
            if (user == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            List<Room> rooms;
            if (UserRole.OWNER.equals(user.getRole())) {
                rooms = repo.findByPostedBy(user.getId());
            } else if (UserRole.DALALI.equals(user.getRole())) {
                rooms = repo.findByDalaliIdOrPostedBy(user.getId(), user.getId());
            } else if (isAdminRole(user)) {
                rooms = repo.findAll();
            } else {
                List<Room> verified = repo.findByVerificationStatus(VerificationStatus.VERIFIED);
                Map<Long, Property> cache = loadParentProperties(verified);
                rooms = verified.stream().filter(r -> isPubliclyVisible(r, cache)).collect(Collectors.toList());
                hydrateBuildingMedia(rooms, cache);
                return ResponseEntity.ok(rooms);
            }
            hydrateBuildingMedia(rooms, null);
            return ResponseEntity.ok(rooms);
        } catch (Exception e) {
            log.error("Error fetching my-properties", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Get all rooms posted by a specific user (owner) - STRICT AUTHORIZATION
    @GetMapping("/owner/{postedBy}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getRoomsByOwner(@PathVariable Long postedBy) {
        try {
            User user = getAuthenticatedUser();
            if (user != null && UserRole.OWNER.equals(user.getRole()) && !user.getId().equals(postedBy) && !isAdminRole(user)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: Owners cannot browse another owner's private listings."));
            }
            List<Room> rooms = repo.findByPostedBy(postedBy);
            Map<Long, Property> propCache = loadParentProperties(rooms);
            boolean privileged = user != null && (user.getId().equals(postedBy) || isAdminRole(user));
            if (!privileged) {
                rooms = rooms.stream()
                        .filter(r -> isPubliclyVisible(r, propCache))
                        .collect(Collectors.toList());
            }
            hydrateBuildingMedia(rooms, propCache);
            return ResponseEntity.ok(rooms);
        } catch (Exception e) {
            log.error("Error fetching rooms for owner {}", postedBy, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Get all available rooms - Returns only verified & available rooms
    @GetMapping("/available")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAvailableRooms() {
        try {
            List<Room> candidate = repo.findByIsAvailableTrueAndVerificationStatus(VerificationStatus.VERIFIED);
            Map<Long, Property> propCache = loadParentProperties(candidate);
            List<Room> rooms = candidate.stream()
                    .filter(r -> isPubliclyVisible(r, propCache))
                    .collect(Collectors.toList());
            hydrateBuildingMedia(rooms, propCache);
            return ResponseEntity.ok(rooms);
        } catch (Exception e) {
            log.error("Error fetching available rooms", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Location suggestions endpoint starting from first character
    // Location suggestions endpoint starting from first character
    @GetMapping("/locations/suggestions")
    @Transactional(readOnly = true)
    public ResponseEntity<List<String>> getLocationSuggestions(@RequestParam(required = false, defaultValue = "") String query) {
        try {
            Set<String> uniqueLocations = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

            // 1. Live locations from Database properties
            List<Room> rooms = repo.findAll();
            for (Room r : rooms) {
                String addr = r.getAddress();
                if (addr != null && !addr.isBlank()) {
                    String[] parts = addr.split(",");
                    for (String part : parts) {
                        String clean = part.trim();
                        if (!clean.isEmpty()) uniqueLocations.add(clean);
                    }
                    uniqueLocations.add(addr.trim());
                }
                if (r.getNeighbourhoodPlaces() != null) {
                    for (String np : r.getNeighbourhoodPlaces()) {
                        if (np != null && !np.isBlank()) uniqueLocations.add(np.trim());
                    }
                }
                if (r.getNearestCampus() != null && !r.getNearestCampus().isBlank()) {
                    uniqueLocations.add(r.getNearestCampus().trim());
                }
            }

            // 2. Canonical Tanzanian urban areas & campuses to guarantee instant reload on 1st letter
            List<String> tzHubs = Arrays.asList(
                "Sinza", "Sinza Mori", "Sinza Palestina", "Sinza Mugabe", "Sinza Kijiweni", "Sinza Kwa Remmy",
                "Mikocheni", "Mikocheni A", "Mikocheni B", "Regent Estate, Mikocheni", "Shoppers Plaza, Mikocheni", "Palm Village, Mikocheni",
                "Masaki", "Msasani", "Oysterbay", "Ada Estate", "Namanga", "Coco Beach",
                "Kijitonyama", "Makumbusho", "Victoria", "Morocco", "Mwenge", "Mlimani City", "Survey",
                "University of Dar es Salaam (UDSM)", "Ardhi University (ARU)", "Makongo Juu", "Changanyikeni",
                "Kawe", "Mbezi Beach", "Mbezi Beach Africana", "Mbezi Tanki Bovu", "Goba", "Salasala", "Tegeta", "Kunduchi", "Bahari Beach", "Boko", "Bunju", "Madale",
                "Ubungo", "Ubungo Riverside", "Kimara", "Kimara Korogwe", "Kimara Mwisho", "Kimara Baruti", "Mbezi Luis", "Kibamba", "Mabibo", "Manzese", "Magomeni",
                "Kariakoo", "Ilala", "Upanga", "Posta", "Kivukoni", "City Centre", "Tabata", "Segerea", "Kinyerezi",
                "Kigamboni", "Ferry", "Tuangoma", "Mbagala", "Temeke", "Chang'ombe", "Kurasini", "Tandika",
                "Institute of Finance Management (IFM)", "College of Business Education (CBE)", "Dar es Salaam Institute of Technology (DIT)",
                "Dodoma", "Dodoma City", "Area C, Dodoma", "Area D, Dodoma", "Kizota", "Nzuguni", "University of Dodoma (UDOM)",
                "Arusha", "Arusha City", "Njiro", "Sakina", "Kijenge", "Sanawari",
                "Mwanza", "Mwanza City", "Nyamagana", "Ilemela", "Capripoint", "Kirumba",
                "Morogoro", "Morogoro Town", "Sua", "Kilakala",
                "Zanzibar", "Stone Town", "Mbweni", "Chukwani", "Bububu"
            );
            uniqueLocations.addAll(tzHubs);

            String q = query == null ? "" : query.trim().toLowerCase();
            if (q.isEmpty()) {
                // Return top popular hubs
                List<String> defaultHubs = Arrays.asList("Sinza", "Mikocheni", "Masaki", "Mwenge", "Mbezi Beach", "Kijitonyama", "University of Dar es Salaam (UDSM)", "Kariakoo", "Kigamboni");
                return ResponseEntity.ok(defaultHubs);
            }

            List<String> exactMatches = new ArrayList<>();
            List<String> prefixMatches = new ArrayList<>();
            List<String> wordPrefixMatches = new ArrayList<>();
            List<String> substringMatches = new ArrayList<>();

            for (String loc : uniqueLocations) {
                String lower = loc.toLowerCase();
                if (lower.equals(q)) {
                    exactMatches.add(loc);
                } else if (lower.startsWith(q)) {
                    prefixMatches.add(loc);
                } else {
                    boolean wordPref = false;
                    for (String w : lower.split("[\\s,()\\-]+")) {
                        if (w.startsWith(q)) {
                            wordPref = true;
                            break;
                        }
                    }
                    if (wordPref) {
                        wordPrefixMatches.add(loc);
                    } else if (lower.contains(q)) {
                        substringMatches.add(loc);
                    }
                }
            }

            exactMatches.sort(String.CASE_INSENSITIVE_ORDER);
            prefixMatches.sort(String.CASE_INSENSITIVE_ORDER);
            wordPrefixMatches.sort(String.CASE_INSENSITIVE_ORDER);
            substringMatches.sort(String.CASE_INSENSITIVE_ORDER);

            List<String> results = new ArrayList<>();
            results.addAll(exactMatches);
            results.addAll(prefixMatches);
            results.addAll(wordPrefixMatches);
            results.addAll(substringMatches);

            // Limit to top 25 matches for high performance
            if (results.size() > 25) {
                results = results.subList(0, 25);
            }

            return ResponseEntity.ok(results);
        } catch (Exception e) {
            log.warn("Error generating location suggestions", e);
            return ResponseEntity.ok(new ArrayList<>());
        }
    }

    // Admin: Get pending properties
    @GetMapping("/admin/pending")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Room>>> getPendingPropertiesForAdmin() {
        try {
            User user = getAuthenticatedUser();
            if (user == null || !isAdminRole(user)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Admin access required"));
            }
            List<Room> pending = repo.findByVerificationStatus(VerificationStatus.PENDING);
            return ResponseEntity.ok(new ApiResponse<>(true, pending, "Pending properties retrieved"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Admin: Verify property
    @PutMapping("/admin/{id}/verify")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> verifyPropertyForAdmin(@PathVariable Long id) {
        try {
            User user = getAuthenticatedUser();
            if (user == null || !isAdminRole(user)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Admin access required"));
            }
            Room room = repo.findById(id).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Property not found"));
            }
            room.approve();
            room.setVerifiedBy(user.getId());
            repo.saveAndFlush(room);

            // If this unit belongs to a building property still marked DRAFT/PENDING, mark property AVAILABLE too
            if (room.getPropertyId() != null) {
                propertyRepository.findById(room.getPropertyId()).ifPresent(prop -> {
                    if (prop.getStatus() == null || "DRAFT".equalsIgnoreCase(prop.getStatus()) || "PENDING".equalsIgnoreCase(prop.getStatus())) {
                        prop.setStatus("AVAILABLE");
                        prop.setUpdatedAt(LocalDateTime.now());
                        propertyRepository.saveAndFlush(prop);
                    }
                });
            }

            try {
                notificationService.notifyPropertyStatusUpdated(room, "VERIFIED", null);
            } catch (Exception notifEx) {
                log.warn("Failed to send property verification notification for room {}: {}", id, notifEx.getMessage());
            }
            auditService.log("VERIFY_PROPERTY", "Room", id.toString(), "Property verified by admin: " + user.getEmail());
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Property verified successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Admin: Reject property
    @PutMapping("/admin/{id}/reject")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> rejectPropertyForAdmin(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> request) {
        try {
            User user = getAuthenticatedUser();
            if (user == null || !isAdminRole(user)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Admin access required"));
            }
            Room room = repo.findById(id).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Property not found"));
            }
            String reason = (request != null && request.containsKey("reason")) ? request.get("reason") : "No reason provided";
            room.reject(reason);
            room.setVerifiedBy(user.getId());
            repo.save(room);
            try {
                notificationService.notifyPropertyStatusUpdated(room, "REJECTED", reason);
            } catch (Exception notifEx) {
                log.warn("Failed to send property rejection notification for room {}: {}", id, notifEx.getMessage());
            }
            auditService.log("REJECT_PROPERTY", "Room", id.toString(), "Property rejected by admin: " + user.getEmail() + ". Reason: " + reason);
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Property rejected"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Admin: Suspend property
    @PutMapping("/admin/{id}/suspend")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> suspendPropertyForAdmin(@PathVariable Long id) {
        try {
            User user = getAuthenticatedUser();
            if (user == null || !isAdminRole(user)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Admin access required"));
            }
            Room room = repo.findById(id).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Property not found"));
            }
            room.setStatus("SUSPENDED");
            room.setAvailable(false);
            repo.save(room);
            auditService.log("SUSPEND_PROPERTY", "Room", id.toString(), "Property suspended by admin: " + user.getEmail());
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Property suspended successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Admin: Unsuspend property
    @PutMapping("/admin/{id}/unsuspend")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> unsuspendPropertyForAdmin(@PathVariable Long id) {
        try {
            User user = getAuthenticatedUser();
            if (user == null || !isAdminRole(user)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Admin access required"));
            }
            Room room = repo.findById(id).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Property not found"));
            }
            room.setStatus("AVAILABLE");
            room.setAvailable(true);
            repo.save(room);
            try {
                notificationService.notifyRoomAvailable(room);
            } catch (Exception notifEx) {
                log.warn("Failed to notify room subscribers for room {}: {}", id, notifEx.getMessage());
            }
            auditService.log("UNSUSPEND_PROPERTY", "Room", id.toString(), "Property unsuspended by admin: " + user.getEmail());
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Property unsuspended successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Get rooms by status - strict visibility filtering
    @GetMapping("/status/{status}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getRoomsByStatus(@PathVariable String status) {
        try {
            User user = getAuthenticatedUser();
            List<Room> candidate = repo.findByStatus(status);
            Map<Long, Property> propCache = loadParentProperties(candidate);
            List<Room> rooms = candidate.stream()
                    .filter(r -> canViewRoom(r, user, propCache))
                    .collect(Collectors.toList());
            hydrateBuildingMedia(rooms, propCache);
            return ResponseEntity.ok(rooms);
        } catch (Exception e) {
            log.error("Error fetching rooms by status {}", status, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    @GetMapping("/property/{propertyId}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Room>>> getRoomsByProperty(@PathVariable Long propertyId) {
        try {
            User user = getAuthenticatedUser();
            Property prop = propertyRepository.findById(propertyId).orElse(null);
            Map<Long, Property> propCache = prop != null ? Map.of(prop.getId(), prop) : Collections.emptyMap();
            boolean privileged = user != null && (isAdminRole(user)
                    || (prop != null && prop.getOwnerId() != null && prop.getOwnerId().equals(user.getId())));

            if (prop != null && isInactiveOrUnpublishedStatus(prop.getStatus()) && !privileged) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: This property is not publicly visible."));
            }

            List<Room> rooms = repo.findByPropertyId(propertyId).stream()
                    .filter(r -> privileged || isPubliclyVisible(r, propCache))
                    .collect(Collectors.toCollection(ArrayList::new));
            hydrateBuildingMedia(rooms, propCache);

            rooms.sort(Comparator
                    .comparing((Room r) -> r.getFloorNumber() != null ? r.getFloorNumber() : Integer.MAX_VALUE)
                    .thenComparing(r -> r.getUnitNumber() != null ? r.getUnitNumber() : "")
                    .thenComparing(r -> r.getId() != null ? r.getId() : 0L));
            return ResponseEntity.ok(new ApiResponse<>(true, rooms, "Rooms for property retrieved"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // ==================== BOOKING COUNT ENDPOINT ====================

    @GetMapping("/{roomId}/bookings/count")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Integer>> getBookingCount(@PathVariable Long roomId) {
        try {
            Room room = repo.findById(roomId).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Room not found"));
            }
            return ResponseEntity.ok(new ApiResponse<>(true, room.getBookingsCount(), "Count retrieved"));
        } catch (Exception e) {
            log.error("Error fetching booking count for room {}", roomId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // ==================== METADATA ENDPOINTS ====================

    @GetMapping("/types")
    @Transactional(readOnly = true)
    public ResponseEntity<List<String>> getPropertyTypes() {
        return ResponseEntity.ok(Arrays.asList("Single Room", "Self-Contained", "Apartment", "House", "Office / Frame"));
    }

    @GetMapping("/areas")
    @Transactional(readOnly = true)
    public ResponseEntity<List<String>> getAreaSuggestions() {
        try {
            List<String> addresses = repo.findDistinctAddresses();
            java.util.Set<String> areas = new java.util.HashSet<>();
            
            for (String addr : addresses) {
                if (addr == null || addr.isEmpty()) continue;
                String[] parts = addr.split(",");
                if (parts.length > 0) {
                    areas.add(parts[0].trim());
                }
            }
            
            return ResponseEntity.ok(new ArrayList<>(areas));
        } catch (Exception e) {
            log.warn("Error fetching area suggestions", e);
            return ResponseEntity.ok(new ArrayList<>());
        }
    }

    @GetMapping("/amenities")
    @Transactional(readOnly = true)
    public ResponseEntity<List<String>> getStandardAmenities() {
        return ResponseEntity.ok(Arrays.asList(
                "Maji ya DAWASA (24/7 Flow)",
                "LUKU ya Kujitegemea (Private Meter)",
                "Reserve Water Tank (Simtank)",
                "WiFi",
                "Parking ya Gari",
                "Air Conditioning (AC)",
                "Furnished",
                "Security (Mlinzi / Fensi)",
                "Balcony",
                "Water Included",
                "Electricity Included",
                "Pool",
                "Gym"
        ));
    }

    // ==================== DALALI (AGENT) ENDPOINTS ====================

    // Get properties managed by a specific dalali agent - STRICT AUTHORIZATION
    @GetMapping("/dalali/{dalaliId}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Room>>> getRoomsByDalali(@PathVariable Long dalaliId) {
        try {
            User user = getAuthenticatedUser();
            if (user != null && UserRole.DALALI.equals(user.getRole()) && !user.getId().equals(dalaliId) && !isAdminRole(user)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: Dalalis cannot browse another agent's private listings."));
            }
            List<Room> rooms = repo.findByDalaliId(dalaliId);
            Map<Long, Property> propCache = loadParentProperties(rooms);
            boolean privileged = user != null && (user.getId().equals(dalaliId) || isAdminRole(user));
            if (!privileged) {
                rooms = rooms.stream()
                        .filter(r -> isPubliclyVisible(r, propCache))
                        .collect(Collectors.toList());
            }
            hydrateBuildingMedia(rooms, propCache);
            return ResponseEntity.ok(new ApiResponse<>(true, rooms, "Properties retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Get pending properties for a dalali
    @GetMapping("/dalali/{dalaliId}/pending")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Room>>> getPendingPropertiesByDalali(@PathVariable Long dalaliId) {
        User user = getAuthenticatedUser();
        if (user == null || (!user.getId().equals(dalaliId) && !isAdminRole(user))) {
            return ResponseEntity.status(user == null ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Access denied"));
        }
        try {
            List<Room> rooms = repo.findPendingPropertiesByDalali(dalaliId);
            hydrateBuildingMedia(rooms, null);
            return ResponseEntity.ok(new ApiResponse<>(true, rooms, "Pending properties retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Get rented properties for a dalali
    @GetMapping("/dalali/{dalaliId}/rented")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Room>>> getRentedPropertiesByDalali(@PathVariable Long dalaliId) {
        User user = getAuthenticatedUser();
        if (user == null || (!user.getId().equals(dalaliId) && !isAdminRole(user))) {
            return ResponseEntity.status(user == null ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Access denied"));
        }
        try {
            List<Room> rooms = repo.findRentedPropertiesByDalali(dalaliId);
            hydrateBuildingMedia(rooms, null);
            return ResponseEntity.ok(new ApiResponse<>(true, rooms, "Rented properties retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Get available properties for a dalali
    @GetMapping("/dalali/{dalaliId}/available")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Room>>> getAvailablePropertiesByDalali(@PathVariable Long dalaliId) {
        try {
            List<Room> candidate = repo.findAvailablePropertiesByDalali(dalaliId);
            Map<Long, Property> propCache = loadParentProperties(candidate);
            List<Room> rooms = candidate.stream()
                    .filter(r -> isPubliclyVisible(r, propCache))
                    .collect(Collectors.toList());
            hydrateBuildingMedia(rooms, propCache);
            return ResponseEntity.ok(new ApiResponse<>(true, rooms, "Available properties retrieved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Approve a property (Admin only)
    @PutMapping("/{roomId}/approve")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> approveProperty(@PathVariable Long roomId) {
        try {
            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            if (!isAdminRole(currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Admin access required to approve properties."));
            }
            Room room = repo.findById(roomId).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Room not found"));
            }

            room.approve();
            room.setVerifiedBy(currentUser.getId());
            repo.save(room);
            
            auditService.log("APPROVE_PROPERTY", "Room", roomId.toString(), "Property approved: " + room.getTitle());

            return ResponseEntity.ok(new ApiResponse<>(true, null, "Property approved successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Reject a property (Admin only)
    @PutMapping("/{roomId}/reject")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> rejectProperty(
            @PathVariable Long roomId,
            @RequestParam(required = false) String reason) {
        try {
            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            if (!isAdminRole(currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Admin access required to reject properties."));
            }
            Room room = repo.findById(roomId).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Room not found"));
            }

            room.reject(reason != null ? reason : "No reason provided");
            room.setVerifiedBy(currentUser.getId());
            repo.save(room);
            
            auditService.log("REJECT_PROPERTY", "Room", roomId.toString(), "Property rejected: " + room.getTitle() + ". Reason: " + reason);

            return ResponseEntity.ok(new ApiResponse<>(true, null, "Property rejected"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Mark property as rented (Owner, Dalali, or Admin only)
    @PutMapping("/{roomId}/rented")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> markAsRented(@PathVariable Long roomId) {
        try {
            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            Room room = repo.findById(roomId).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Room not found"));
            }
            if (!canManageRoomMedia(room, currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to update this property."));
            }

            room.markAsRented();
            repo.save(room);

            return ResponseEntity.ok(new ApiResponse<>(true, null, "Property marked as rented"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Mark property as featured (Admin only)
    @PutMapping("/{roomId}/featured")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> markAsFeatured(@PathVariable Long roomId) {
        try {
            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required"));
            }
            if (!isAdminRole(currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Admin access required to feature properties."));
            }
            Room room = repo.findById(roomId).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Room not found"));
            }

            room.setFeatured(true);
            repo.save(room);

            return ResponseEntity.ok(new ApiResponse<>(true, null, "Property marked as featured"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Increment interested count
    @PostMapping("/{roomId}/interested")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> incrementInterested(@PathVariable Long roomId) {
        try {
            repo.incrementInterestedCount(roomId);
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Interested count incremented"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Check if room is available for booking
    @GetMapping("/{roomId}/is-available")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Boolean>> isRoomAvailableForBooking(@PathVariable Long roomId) {
        try {
            boolean isAvailable = repo.isRoomAvailableForBooking(roomId);
            return ResponseEntity.ok(new ApiResponse<>(true, isAvailable, null));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Get featured properties (publicly visible only)
    @GetMapping("/featured")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Room>>> getFeaturedProperties() {
        try {
            List<Room> candidate = repo.findByFeaturedTrue();
            Map<Long, Property> propCache = loadParentProperties(candidate);
            List<Room> featured = candidate.stream()
                    .filter(r -> isPubliclyVisible(r, propCache))
                    .collect(Collectors.toList());
            hydrateBuildingMedia(featured, propCache);
            return ResponseEntity.ok(new ApiResponse<>(true, featured, "Featured properties retrieved"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Search properties by keyword (publicly visible only)
    @GetMapping("/search")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Room>>> searchProperties(@RequestParam String keyword) {
        try {
            List<Room> candidate = repo.searchByKeyword(keyword);
            Map<Long, Property> propCache = loadParentProperties(candidate);
            List<Room> results = candidate.stream()
                    .filter(r -> isPubliclyVisible(r, propCache))
                    .collect(Collectors.toList());
            hydrateBuildingMedia(results, propCache);
            return ResponseEntity.ok(new ApiResponse<>(true, results, "Search results retrieved"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // Get properties by price range (publicly visible only)
    @GetMapping("/price-range")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Room>>> getPropertiesByPriceRange(
            @RequestParam double min,
            @RequestParam double max) {
        try {
            List<Room> candidate = repo.findByPriceBetween(min, max);
            Map<Long, Property> propCache = loadParentProperties(candidate);
            List<Room> results = candidate.stream()
                    .filter(r -> isPubliclyVisible(r, propCache))
                    .collect(Collectors.toList());
            hydrateBuildingMedia(results, propCache);
            return ResponseEntity.ok(new ApiResponse<>(true, results, "Properties retrieved by price range"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Error: " + e.getMessage()));
        }
    }

    // ==================== MEDIA UPLOAD ENDPOINTS ====================

    // Upload images for a room
    @PostMapping("/{roomId}/images")
    @Transactional
    public ResponseEntity<ApiResponse<List<String>>> uploadRoomImages(
            @PathVariable Long roomId,
            @RequestParam("images") MultipartFile[] files) {

        try {
            if (files == null || files.length == 0) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, null, "No image files provided for upload."));
            }

            for (MultipartFile file : files) {
                if (file.getSize() > 10 * 1024 * 1024) {
                    return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                            .body(new ApiResponse<>(false, null, "Image file too large: " + file.getOriginalFilename() + ". Max size is 10MB per image."));
                }
            }

            Room room = repo.findById(roomId).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Property not found with id: " + roomId));
            }

            // Verify Ownership for media upload
            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to upload media."));
            }
            if (!canManageRoomMedia(room, currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to upload media to this property."));
            }

            List<String> imageUrls = new ArrayList<>();
            Path uploadPath = getUploadBasePath().resolve("rooms").resolve(String.valueOf(roomId)).resolve("images");
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            for (MultipartFile file : files) {
                String originalFileName = file.getOriginalFilename();
                String contentType = file.getContentType();
                String fileExtension = "";
                
                if (contentType != null) {
                    if (contentType.equals("image/webp") || (originalFileName != null && originalFileName.toLowerCase().endsWith(".webp"))) {
                        fileExtension = ".webp";
                    } else if (contentType.equals("image/jpeg")) {
                        fileExtension = ".jpg";
                    } else if (contentType.equals("image/png")) {
                        fileExtension = ".png";
                    }
                }
                
                if (fileExtension.isEmpty() && originalFileName != null && originalFileName.contains(".")) {
                    fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
                } else if (fileExtension.isEmpty()) {
                    fileExtension = ".jpg";
                }
                
                String fileName = UUID.randomUUID().toString() + fileExtension;
                String fileUrl = "/uploads/rooms/" + roomId + "/images/" + fileName;
                mediaStorageService.storeMedia(fileUrl, contentType, file.getBytes());
                imageUrls.add(fileUrl);
            }

            // Re-fetch to ensure we are in a clean state within the transaction
            Room managedRoom = repo.findById(roomId)
                    .orElseThrow(() -> new RuntimeException("Room not found with id: " + roomId));

            if (managedRoom.getImages() == null) {
                managedRoom.setImages(new ArrayList<>());
            }
            
            // Add new images directly to the managed collection
            managedRoom.getImages().addAll(imageUrls);
            
            // Update metadata
            managedRoom.setImageCount(managedRoom.getImages().size());
            managedRoom.setUpdatedAt(LocalDateTime.now());
            
            // Save and flush to commit immediately
            repo.saveAndFlush(managedRoom);

            log.info("Room {} images updated in DB. Total count: {}", roomId, managedRoom.getImages().size());

            return ResponseEntity.ok(new ApiResponse<>(true, managedRoom.getImages(), "Images uploaded successfully"));

        } catch (Exception e) {
            log.error("Failed to upload images for room {}", roomId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Failed to upload images: " + e.getMessage()));
        }
    }

    // Upload video for a room
    @PostMapping("/{roomId}/video")
    public ResponseEntity<ApiResponse<String>> uploadRoomVideo(
            @PathVariable Long roomId,
            @RequestParam("video") MultipartFile file) {

        try {
            Room room = repo.findById(roomId)
                    .orElseThrow(() -> new RuntimeException("Room not found with id: " + roomId));

            // Verify Ownership for video upload
            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to upload video."));
            }
            if (!canManageRoomMedia(room, currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to upload video to this property."));
            }

            if (file.getSize() > 100 * 1024 * 1024) {
                return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                        .body(new ApiResponse<>(false, null, "Video file too large. Max size is 100MB"));
            }

            Path uploadPath = getUploadBasePath().resolve("rooms").resolve(String.valueOf(roomId)).resolve("videos");
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            String originalFileName = file.getOriginalFilename();
            String fileExtension = "";
            if (originalFileName != null && originalFileName.contains(".")) {
                fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
            }
            String fileName = "room_video" + (fileExtension.isEmpty() ? ".mp4" : fileExtension);
            String videoUrl = "/uploads/rooms/" + roomId + "/videos/" + fileName;
            mediaStorageService.storeMediaStream(videoUrl, file.getContentType(), file.getInputStream());

            room.setVideoUrl(videoUrl);
            room.setHasVideo(true);
            room.setUpdatedAt(LocalDateTime.now());
            repo.save(room);

            return ResponseEntity.ok(new ApiResponse<>(true, videoUrl, "Video uploaded successfully"));

        } catch (Exception e) {
            log.error("Failed to upload video for room {}", roomId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Failed to upload video: " + e.getMessage()));
        }
    }

    // Upload contract for a room
    @PostMapping("/{roomId}/contract")
    @Transactional
    public ResponseEntity<ApiResponse<String>> uploadRoomContract(
            @PathVariable Long roomId,
            @RequestParam("contract") MultipartFile file) {

        try {
            Room room = repo.findById(roomId)
                    .orElseThrow(() -> new RuntimeException("Room not found with id: " + roomId));

            // Verify Ownership for contract upload
            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to upload contract."));
            }
            if (!canManageRoomMedia(room, currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to upload contract to this property."));
            }

            if (file.getSize() > 10 * 1024 * 1024) {
                return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                        .body(new ApiResponse<>(false, null, "Contract file too large. Max size is 10MB"));
            }

            Path uploadPath = getUploadBasePath().resolve("rooms").resolve(String.valueOf(roomId)).resolve("contracts");
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            String originalFileName = file.getOriginalFilename();
            String fileExtension = "";
            if (originalFileName != null && originalFileName.contains(".")) {
                fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
            }
            String fileName = UUID.randomUUID().toString() + (fileExtension.isEmpty() ? ".pdf" : fileExtension);
            String contractUrl = "/uploads/rooms/" + roomId + "/contracts/" + fileName;
            mediaStorageService.storeMedia(contractUrl, file.getContentType(), file.getBytes());

            room.setContractUrl(contractUrl);
            room.setHasContract(true);
            room.setUpdatedAt(LocalDateTime.now());
            repo.save(room);

            return ResponseEntity.ok(new ApiResponse<>(true, contractUrl, "Contract uploaded successfully"));

        } catch (Exception e) {
            log.error("Failed to upload contract for room {}", roomId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Failed to upload contract: " + e.getMessage()));
        }
    }

    // Publish a saved DRAFT room after media attachment succeeds
    @PutMapping("/{roomId}/publish")
    @Transactional
    public ResponseEntity<ApiResponse<Room>> publishRoom(@PathVariable Long roomId) {
        try {
            Room room = repo.findById(roomId).orElse(null);
            if (room == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Room not found with id: " + roomId));
            }
            User currentUser = getAuthenticatedUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to publish room."));
            }
            if (!canManageRoomMedia(room, currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to publish this room."));
            }

            room.setStatus("AVAILABLE");
            room.setAvailable(true);
            room.setUpdatedAt(LocalDateTime.now());
            Room saved = repo.saveAndFlush(room);
            log.info("Room {} published by user {}", roomId, currentUser.getId());
            return ResponseEntity.ok(new ApiResponse<>(true, saved, "Room published successfully"));
        } catch (Exception e) {
            log.error("Failed to publish room {}", roomId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Failed to publish room: " + e.getMessage()));
        }
    }
}