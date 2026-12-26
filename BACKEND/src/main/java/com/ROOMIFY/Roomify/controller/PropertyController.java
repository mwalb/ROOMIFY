package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.dto.PropertyResponseDTO;
import com.ROOMIFY.Roomify.model.Property;
import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.model.VerificationStatus;
import com.ROOMIFY.Roomify.repository.PropertyRepository;
import com.ROOMIFY.Roomify.repository.RoomRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import com.ROOMIFY.Roomify.service.MediaStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/properties")
public class PropertyController {

    private static final Logger log = LoggerFactory.getLogger(PropertyController.class);

    @Autowired
    private PropertyRepository repository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private MediaStorageService mediaStorageService;

    private boolean canManageProperty(Property property, User currentUser) {
        if (currentUser == null || property == null) return false;
        if (currentUserService.isAdmin(currentUser)) return true;
        return property.getOwnerId() != null && property.getOwnerId().equals(currentUser.getId());
    }

    private boolean isInactiveStatus(String status) {
        if (status == null) return false;
        String norm = status.trim().toUpperCase(Locale.ROOT);
        return "DRAFT".equals(norm) || "REJECTED".equals(norm) || "SUSPENDED".equals(norm);
    }

    private boolean isPubliclyVisibleUnit(Room unit) {
        if (unit == null) return false;
        return unit.getVerificationStatus() == VerificationStatus.VERIFIED && !isInactiveStatus(unit.getStatus());
    }

    /**
     * Merges building-level images onto a unit while keeping any unit-specific extra photos.
     * Building images appear first (preserving cover order) without duplicates.
     */
    private void mergeBuildingMediaOntoUnits(Property property, List<Room> units) {
        List<String> buildingImages = property.getImages() != null ? property.getImages() : Collections.emptyList();
        boolean hasBuildingImages = !buildingImages.isEmpty();
        boolean hasBuildingVideo = property.getVideoUrl() != null && !property.getVideoUrl().isBlank();
        boolean hasBuildingContract = property.getContractUrl() != null && !property.getContractUrl().isBlank();

        for (Room unit : units) {
            if (hasBuildingImages) {
                LinkedHashSet<String> merged = new LinkedHashSet<>(buildingImages);
                if (unit.getImages() != null) {
                    merged.addAll(unit.getImages());
                }
                List<String> mergedList = new ArrayList<>(merged);
                unit.setImages(mergedList);
                unit.setImageCount(mergedList.size());
            }
            if (hasBuildingVideo && (unit.getVideoUrl() == null || unit.getVideoUrl().isBlank())) {
                unit.setVideoUrl(property.getVideoUrl());
                unit.setHasVideo(true);
            }
            if (hasBuildingContract && (unit.getContractUrl() == null || unit.getContractUrl().isBlank())) {
                unit.setContractUrl(property.getContractUrl());
                unit.setHasContract(true);
            }
        }
    }

    private List<Room> resolveVisibleUnits(Property p, User currentUser) {
        List<Room> rawUnits = p.getUnits() != null ? new ArrayList<>(p.getUnits()) : new ArrayList<>();
        boolean privileged = canManageProperty(p, currentUser);
        List<Room> visibleUnits = privileged
                ? rawUnits
                : rawUnits.stream().filter(this::isPubliclyVisibleUnit).collect(Collectors.toCollection(ArrayList::new));
        mergeBuildingMediaOntoUnits(p, visibleUnits);
        return visibleUnits;
    }

    private boolean canViewProperty(Property p, User currentUser) {
        if (p == null) return false;
        if (canManageProperty(p, currentUser)) return true;
        if (isInactiveStatus(p.getStatus())) return false;
        List<Room> rawUnits = p.getUnits() != null ? p.getUnits() : Collections.emptyList();
        if (rawUnits.isEmpty()) return true;
        return rawUnits.stream().anyMatch(this::isPubliclyVisibleUnit);
    }

    private List<PropertyResponseDTO> toDTOList(List<Property> properties, User currentUser) {
        if (properties.isEmpty()) return Collections.emptyList();

        List<Property> visibleProperties = properties.stream()
                .filter(p -> canViewProperty(p, currentUser))
                .collect(Collectors.toList());
        if (visibleProperties.isEmpty()) return Collections.emptyList();

        Set<Long> ownerIds = visibleProperties.stream()
                .map(Property::getOwnerId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, User> ownerMap = ownerIds.isEmpty() ? Collections.emptyMap() :
                userRepository.findAllById(ownerIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        return visibleProperties.stream()
                .map(p -> PropertyResponseDTO.fromEntity(p, ownerMap.get(p.getOwnerId()), resolveVisibleUnits(p, currentUser)))
                .collect(Collectors.toList());
    }

    private PropertyResponseDTO toDTO(Property p) {
        User owner = p.getOwnerId() != null ? userRepository.findById(p.getOwnerId()).orElse(null) : null;
        return PropertyResponseDTO.fromEntity(p, owner);
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<PropertyResponseDTO>>> getAll() {
        User currentUser = currentUserService.getCurrentUser();
        return ResponseEntity.ok(new ApiResponse<>(true, toDTOList(repository.findAll(), currentUser), "Properties retrieved"));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<PropertyResponseDTO>> getById(@PathVariable Long id) {
        Property p = repository.findById(id).orElse(null);
        if (p == null) {
            return ResponseEntity.notFound().build();
        }
        User currentUser = currentUserService.getCurrentUser();
        p.getUnits().size();
        if (!canViewProperty(p, currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Access denied: This property is not publicly visible."));
        }
        User owner = p.getOwnerId() != null ? userRepository.findById(p.getOwnerId()).orElse(null) : null;
        List<Room> visibleUnits = resolveVisibleUnits(p, currentUser);
        return ResponseEntity.ok(new ApiResponse<>(true, PropertyResponseDTO.fromEntity(p, owner, visibleUnits), "Property found"));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponse<PropertyResponseDTO>> create(@RequestBody Property property) {
        try {
            if (property == null) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Property payload cannot be null"));
            }

            // Always require an authenticated user before creating a building property
            User currentUser = currentUserService.getCurrentUser();
            if (currentUser == null) {
                log.warn("Property creation rejected: unauthenticated request");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to create property."));
            }

            if (property.getOwnerId() == null || property.getOwnerId() == 0L) {
                property.setOwnerId(currentUser.getId());
            } else if (!currentUser.getId().equals(property.getOwnerId()) && !currentUserService.isAdmin(currentUser)) {
                log.warn("Property creation rejected: userId={} attempted to create property for ownerId={}",
                        currentUser.getId(), property.getOwnerId());
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You cannot create properties for another user."));
            }

            // Synchronize owner details from User entity
            User owner = userRepository.findById(property.getOwnerId()).orElse(currentUser);
            if (owner != null) {
                property.setOwnerName(owner.getName());
                if (property.getContactPhone() == null || property.getContactPhone().isBlank()) {
                    property.setContactPhone(owner.getPhone());
                }
                if (property.getContactEmail() == null || property.getContactEmail().isBlank()) {
                    property.setContactEmail(owner.getEmail());
                }
            }

            // Validate essential building property fields
            if (property.getTitle() == null || property.getTitle().isBlank()) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Building property title is required."));
            }

            boolean hasCoords = property.getLatitude() != 0.0 || property.getLongitude() != 0.0;
            boolean hasAddress = property.getAddress() != null && !property.getAddress().isBlank()
                    && !"No location selected".equalsIgnoreCase(property.getAddress().trim());
            if (!hasCoords && !hasAddress) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Please pin the building location on the map."));
            }

            // Auto-populate region/district/mtaa from the map address when not explicitly provided
            populateLocationMetadata(property);

            if (property.getStatus() == null || property.getStatus().isBlank()) {
                property.setStatus("AVAILABLE");
            }
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            if (property.getCreatedAt() == null) property.setCreatedAt(now);
            if (property.getUpdatedAt() == null) property.setUpdatedAt(now);

            // Obey 3NF: Link units to property if they exist in request
            if (property.getUnits() != null) {
                for (Room unit : property.getUnits()) {
                    unit.setProperty(property);
                    unit.setPostedBy(property.getOwnerId());
                    unit.setOwnerName(property.getOwnerName());
                    unit.setContactPhone(property.getContactPhone());
                    unit.setContactEmail(property.getContactEmail());
                    unit.setAddress(property.getAddress());
                    if (unit.getLatitude() == 0.0 && property.getLatitude() != 0.0) {
                        unit.setLatitude(property.getLatitude());
                    }
                    if (unit.getLongitude() == 0.0 && property.getLongitude() != 0.0) {
                        unit.setLongitude(property.getLongitude());
                    }
                    unit.setRegion(property.getRegion());
                    unit.setDistrict(property.getDistrict());
                    unit.setMtaa(property.getMtaa());
                    if ((unit.getDistanceFromRoad() == null || unit.getDistanceFromRoad() == 0.0) && property.getDistanceFromRoad() != null) {
                        unit.setDistanceFromRoad(property.getDistanceFromRoad());
                    }
                    if (unit.getRentAdvanceMonths() == null || unit.getRentAdvanceMonths() <= 0) {
                        unit.setRentAdvanceMonths(property.getRentAdvanceMonths() != null ? property.getRentAdvanceMonths() : 6);
                    }
                    if (unit.getHasViewingFee() == null) {
                        unit.setHasViewingFee(property.getHasViewingFee() != null ? property.getHasViewingFee() : false);
                    }
                    if ((unit.getFacilitationFee() == null || unit.getFacilitationFee() == 0.0) && Boolean.TRUE.equals(property.getHasViewingFee())) {
                        unit.setFacilitationFee(property.getFacilitationFee() != null ? property.getFacilitationFee() : 0.0);
                    }
                    if (unit.getOwnerAuthorized() == null) {
                        unit.setOwnerAuthorized(property.getOwnerAuthorized() != null ? property.getOwnerAuthorized() : true);
                    }
                    if ((unit.getAmenities() == null || unit.getAmenities().isEmpty()) && property.getAmenities() != null) {
                        unit.setAmenities(new ArrayList<>(property.getAmenities()));
                    }
                    if ((unit.getRules() == null || unit.getRules().isEmpty()) && property.getRules() != null) {
                        unit.setRules(new ArrayList<>(property.getRules()));
                    }
                    if (unit.getStatus() == null || unit.getStatus().isBlank()) {
                        unit.setStatus("AVAILABLE");
                    }
                    unit.setAvailable("AVAILABLE".equalsIgnoreCase(unit.getStatus()));
                    if (unit.getCreatedAt() == null) unit.setCreatedAt(now);
                    if (unit.getUpdatedAt() == null) unit.setUpdatedAt(now);
                }
            }

            Property saved = repository.saveAndFlush(property);
            if (saved == null || saved.getId() == null) {
                log.error("Property save failed: database flush returned null ID for ownerId={}", property.getOwnerId());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(new ApiResponse<>(false, null, "Database failed to commit property record."));
            }

            if (saved.getUnits() != null && !saved.getUnits().isEmpty()) {
                for (Room unit : saved.getUnits()) {
                    unit.setPropertyId(saved.getId());
                }
                roomRepository.saveAllAndFlush(saved.getUnits());
            }

            log.info("Property created: id={} units={} ownerId={}",
                    saved.getId(), saved.getUnits() != null ? saved.getUnits().size() : 0, saved.getOwnerId());
            return ResponseEntity.ok(new ApiResponse<>(true, PropertyResponseDTO.fromEntity(saved, owner), "Property created successfully"));

        } catch (Exception e) {
            Throwable rootCause = e;
            while (rootCause.getCause() != null && rootCause.getCause() != rootCause) {
                rootCause = rootCause.getCause();
            }
            log.error("Error creating property (ownerId={}): {}",
                    property != null ? property.getOwnerId() : null, rootCause.getMessage(), e);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Failed to create property: " + rootCause.getMessage()));
        }
    }

    @PostMapping("/{propertyId}/images")
    @Transactional
    public ResponseEntity<ApiResponse<List<String>>> uploadPropertyImages(
            @PathVariable Long propertyId,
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

            Property property = repository.findById(propertyId).orElse(null);
            if (property == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Property not found with id: " + propertyId));
            }

            User currentUser = currentUserService.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to upload property media."));
            }
            if (!canManageProperty(property, currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to upload media to this building."));
            }

            List<String> uploadedUrls = new ArrayList<>();
            for (MultipartFile file : files) {
                String originalFileName = file.getOriginalFilename();
                String contentType = file.getContentType();
                String ext = "";
                if (contentType != null) {
                    if (contentType.equals("image/webp") || (originalFileName != null && originalFileName.toLowerCase().endsWith(".webp"))) {
                        ext = ".webp";
                    } else if (contentType.equals("image/jpeg")) {
                        ext = ".jpg";
                    } else if (contentType.equals("image/png")) {
                        ext = ".png";
                    }
                }
                if (ext.isEmpty() && originalFileName != null && originalFileName.contains(".")) {
                    ext = originalFileName.substring(originalFileName.lastIndexOf("."));
                } else if (ext.isEmpty()) {
                    ext = ".jpg";
                }
                String fileName = UUID.randomUUID() + ext;
                String fileUrl = "/uploads/properties/" + propertyId + "/images/" + fileName;
                mediaStorageService.storeMedia(fileUrl, contentType, file.getBytes());
                uploadedUrls.add(fileUrl);
            }

            if (property.getImages() == null) {
                property.setImages(new ArrayList<>());
            }
            property.getImages().addAll(uploadedUrls);
            property.setUpdatedAt(LocalDateTime.now());
            repository.saveAndFlush(property);

            List<Room> units = roomRepository.findByPropertyId(propertyId);
            if (!units.isEmpty()) {
                mergeBuildingMediaOntoUnits(property, units);
                roomRepository.saveAllAndFlush(units);
            }

            log.info("Building property {} images uploaded ({} new, {} total) and synced to {} units",
                    propertyId, uploadedUrls.size(), property.getImages().size(), units.size());
            return ResponseEntity.ok(new ApiResponse<>(true, new ArrayList<>(property.getImages()), "Building images uploaded successfully"));
        } catch (Exception e) {
            log.error("Failed to upload images for property {}", propertyId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Failed to upload building images: " + e.getMessage()));
        }
    }

    @PostMapping("/{propertyId}/video")
    @Transactional
    public ResponseEntity<ApiResponse<String>> uploadPropertyVideo(
            @PathVariable Long propertyId,
            @RequestParam("video") MultipartFile file) {
        try {
            Property property = repository.findById(propertyId).orElse(null);
            if (property == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Property not found with id: " + propertyId));
            }

            User currentUser = currentUserService.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to upload property video."));
            }
            if (!canManageProperty(property, currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to upload video to this building."));
            }

            if (file == null || file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, null, "Video file cannot be empty."));
            }
            if (file.getSize() > 100 * 1024 * 1024) {
                return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                        .body(new ApiResponse<>(false, null, "Video file too large. Max size is 100MB"));
            }

            String originalFileName = file.getOriginalFilename();
            String ext = "";
            if (originalFileName != null && originalFileName.contains(".")) {
                ext = originalFileName.substring(originalFileName.lastIndexOf("."));
            }
            String fileName = "property_video" + (ext.isEmpty() ? ".mp4" : ext);
            String videoUrl = "/uploads/properties/" + propertyId + "/videos/" + fileName;
            mediaStorageService.storeMediaStream(videoUrl, file.getContentType(), file.getInputStream());

            property.setVideoUrl(videoUrl);
            property.setHasVideo(true);
            property.setUpdatedAt(LocalDateTime.now());
            repository.saveAndFlush(property);

            List<Room> units = roomRepository.findByPropertyId(propertyId);
            if (!units.isEmpty()) {
                mergeBuildingMediaOntoUnits(property, units);
                roomRepository.saveAllAndFlush(units);
            }

            log.info("Building property {} video uploaded and synced to {} units", propertyId, units.size());
            return ResponseEntity.ok(new ApiResponse<>(true, videoUrl, "Building video uploaded successfully"));
        } catch (Exception e) {
            log.error("Failed to upload video for property {}", propertyId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Failed to upload building video: " + e.getMessage()));
        }
    }

    @PostMapping("/{propertyId}/contract")
    @Transactional
    public ResponseEntity<ApiResponse<String>> uploadPropertyContract(
            @PathVariable Long propertyId,
            @RequestParam("contract") MultipartFile file) {
        try {
            Property property = repository.findById(propertyId).orElse(null);
            if (property == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Property not found with id: " + propertyId));
            }

            User currentUser = currentUserService.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to upload property contract."));
            }
            if (!canManageProperty(property, currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to upload contract to this building."));
            }

            if (file == null || file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, null, "Contract file cannot be empty."));
            }
            if (file.getSize() > 10 * 1024 * 1024) {
                return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                        .body(new ApiResponse<>(false, null, "Contract file too large. Max size is 10MB"));
            }

            String originalFileName = file.getOriginalFilename();
            String ext = "";
            if (originalFileName != null && originalFileName.contains(".")) {
                ext = originalFileName.substring(originalFileName.lastIndexOf("."));
            }
            String fileName = UUID.randomUUID() + (ext.isEmpty() ? ".pdf" : ext);
            String contractUrl = "/uploads/properties/" + propertyId + "/contracts/" + fileName;
            mediaStorageService.storeMedia(contractUrl, file.getContentType(), file.getBytes());

            property.setContractUrl(contractUrl);
            property.setHasContract(true);
            property.setUpdatedAt(LocalDateTime.now());
            repository.saveAndFlush(property);

            List<Room> units = roomRepository.findByPropertyId(propertyId);
            if (!units.isEmpty()) {
                mergeBuildingMediaOntoUnits(property, units);
                roomRepository.saveAllAndFlush(units);
            }

            return ResponseEntity.ok(new ApiResponse<>(true, contractUrl, "Building contract uploaded successfully"));
        } catch (Exception e) {
            log.error("Failed to upload contract for property {}", propertyId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Failed to upload building contract: " + e.getMessage()));
        }
    }

    @PutMapping("/{propertyId}/publish")
    @Transactional
    public ResponseEntity<ApiResponse<PropertyResponseDTO>> publishProperty(@PathVariable Long propertyId) {
        try {
            Property property = repository.findById(propertyId).orElse(null);
            if (property == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Property not found with id: " + propertyId));
            }

            User currentUser = currentUserService.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiResponse<>(false, null, "Authentication required to publish property."));
            }
            if (!canManageProperty(property, currentUser)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to publish this building."));
            }

            LocalDateTime now = LocalDateTime.now();
            property.setStatus("AVAILABLE");
            property.setUpdatedAt(now);

            List<Room> units = roomRepository.findByPropertyId(propertyId);
            mergeBuildingMediaOntoUnits(property, units);
            for (Room unit : units) {
                if (unit.getStatus() == null || unit.getStatus().isBlank() || "DRAFT".equalsIgnoreCase(unit.getStatus())) {
                    unit.setStatus("AVAILABLE");
                    unit.setAvailable(true);
                } else {
                    unit.setAvailable("AVAILABLE".equalsIgnoreCase(unit.getStatus()));
                }
                unit.setUpdatedAt(now);
            }
            if (!units.isEmpty()) {
                roomRepository.saveAllAndFlush(units);
            }

            Property saved = repository.saveAndFlush(property);
            saved.setUnits(units);
            log.info("Building property {} published with {} units", propertyId, units.size());
            return ResponseEntity.ok(new ApiResponse<>(true, toDTO(saved), "Building published successfully"));
        } catch (Exception e) {
            log.error("Error publishing property {}", propertyId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Failed to publish property: " + e.getMessage()));
        }
    }

    @PostMapping("/{propertyId}/sync-shared-media")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> syncSharedMedia(
            @PathVariable Long propertyId,
            @RequestParam Long sourceUnitId) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required to sync property media."));
        }
        Long currentUserId = currentUser.getId();

        try {
            Room source = roomRepository.findById(sourceUnitId).orElse(null);
            if (source == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Source unit not found with id: " + sourceUnitId));
            }
            if (!currentUserService.canManageRoom(currentUser, source)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to sync media from this unit."));
            }

            if (propertyId != null) {
                Property property = repository.findById(propertyId).orElse(null);
                if (property != null && !canManageProperty(property, currentUser)) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN)
                            .body(new ApiResponse<>(false, null, "Access denied: You do not have permission to update this building."));
                }
                boolean hasImages = source.getImages() != null && !source.getImages().isEmpty();
                boolean hasVideo = source.getVideoUrl() != null && !source.getVideoUrl().isBlank();
                if (property != null && (hasImages || hasVideo)) {
                    if (hasImages && (property.getImages() == null || property.getImages().isEmpty())) {
                        property.setImages(new ArrayList<>(source.getImages()));
                    }
                    if (hasVideo && (property.getVideoUrl() == null || property.getVideoUrl().isBlank())) {
                        property.setVideoUrl(source.getVideoUrl());
                        property.setHasVideo(true);
                    }
                    repository.saveAndFlush(property);
                }

                List<Room> units = roomRepository.findByPropertyId(propertyId);
                if (property != null) {
                    mergeBuildingMediaOntoUnits(property, units);
                    roomRepository.saveAllAndFlush(units);
                } else if (hasImages || hasVideo) {
                    for (Room unit : units) {
                        if (!unit.getId().equals(sourceUnitId)) {
                            if (hasImages && (unit.getImages() == null || unit.getImages().isEmpty())) {
                                unit.setImages(new ArrayList<>(source.getImages()));
                                unit.setImageCount(source.getImages().size());
                            }
                            if (hasVideo && (unit.getVideoUrl() == null || unit.getVideoUrl().isBlank())) {
                                unit.setVideoUrl(source.getVideoUrl());
                                unit.setHasVideo(true);
                            }
                        }
                    }
                    roomRepository.saveAllAndFlush(units);
                }
            }
            log.debug("Shared media synced for propertyId={} sourceUnitId={} userId={}",
                    propertyId, sourceUnitId, currentUserId);
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Shared media synced across units"));
        } catch (Exception e) {
            log.error("Error syncing shared media for propertyId={} userId={}: {}",
                    propertyId, currentUserId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(new ApiResponse<>(false, null, "Failed to sync shared media: " + e.getMessage()));
        }
    }

    @GetMapping("/owner/{ownerId}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<PropertyResponseDTO>>> getByOwner(@PathVariable Long ownerId) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser != null && UserRole.OWNER.equals(currentUser.getRole())
                && !currentUser.getId().equals(ownerId)
                && !currentUserService.isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Access denied: Owners cannot browse another owner's private buildings."));
        }
        return ResponseEntity.ok(new ApiResponse<>(true, toDTOList(repository.findByOwnerId(ownerId), currentUser), "Owner properties retrieved"));
    }

    /**
     * Populates region/district/mtaa/address cleanly from map-pinned coordinates & address
     * so building creation never fails when the user picks a location directly on the map.
     */
    private void populateLocationMetadata(Property property) {
        String rawAddress = property.getAddress() != null ? property.getAddress().trim() : "";
        if ("No location selected".equalsIgnoreCase(rawAddress)) {
            rawAddress = "";
        }

        List<String> parts = new ArrayList<>();
        if (!rawAddress.isBlank()) {
            for (String segment : rawAddress.split(",")) {
                String trimmed = segment.trim();
                if (!trimmed.isBlank() && !"Tanzania".equalsIgnoreCase(trimmed)) {
                    parts.add(trimmed);
                }
            }
        }

        if (property.getMtaa() == null || property.getMtaa().isBlank()) {
            String fallbackMtaa = !parts.isEmpty() ? parts.get(0)
                    : (!rawAddress.isBlank() ? rawAddress : String.format("%.4f, %.4f", property.getLatitude(), property.getLongitude()));
            property.setMtaa(fallbackMtaa);
        }
        if (property.getDistrict() == null || property.getDistrict().isBlank()) {
            String fallbackDistrict = parts.size() >= 2 ? parts.get(1)
                    : (!parts.isEmpty() ? parts.get(0) : property.getMtaa());
            property.setDistrict(fallbackDistrict);
        }
        if (property.getRegion() == null || property.getRegion().isBlank()) {
            String fallbackRegion = parts.size() >= 3 ? parts.get(parts.size() - 1)
                    : (parts.size() >= 2 ? parts.get(1) : "Dar es Salaam");
            property.setRegion(fallbackRegion);
        }

        property.setMtaa(property.getMtaa().trim());
        property.setDistrict(property.getDistrict().trim());
        property.setRegion(property.getRegion().trim());

        if (rawAddress.isBlank()) {
            property.setAddress(property.getMtaa() + ", " + property.getDistrict() + ", " + property.getRegion());
        } else {
            property.setAddress(rawAddress);
        }
    }
}
