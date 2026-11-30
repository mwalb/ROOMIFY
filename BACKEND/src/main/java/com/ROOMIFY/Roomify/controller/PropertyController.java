package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.dto.PropertyResponseDTO;
import com.ROOMIFY.Roomify.model.Property;
import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.repository.PropertyRepository;
import com.ROOMIFY.Roomify.repository.RoomRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/properties")
public class PropertyController {

    @Autowired
    private PropertyRepository repository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CurrentUserService currentUserService;

    private List<PropertyResponseDTO> toDTOList(List<Property> properties) {
        if (properties.isEmpty()) return Collections.emptyList();

        Set<Long> ownerIds = properties.stream()
                .map(Property::getOwnerId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, User> ownerMap = ownerIds.isEmpty() ? Collections.emptyMap() :
                userRepository.findAllById(ownerIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        return properties.stream()
                .map(p -> PropertyResponseDTO.fromEntity(p, ownerMap.get(p.getOwnerId())))
                .collect(Collectors.toList());
    }

    private PropertyResponseDTO toDTO(Property p) {
        User owner = p.getOwnerId() != null ? userRepository.findById(p.getOwnerId()).orElse(null) : null;
        return PropertyResponseDTO.fromEntity(p, owner);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<PropertyResponseDTO>>> getAll() {
        return ResponseEntity.ok(new ApiResponse<>(true, toDTOList(repository.findAll()), "Properties retrieved"));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<PropertyResponseDTO>> getById(@PathVariable Long id) {
        return repository.findById(id)
                .map(p -> {
                    // Force load units if lazy
                    p.getUnits().size(); 
                    return ResponseEntity.ok(new ApiResponse<>(true, toDTO(p), "Property found"));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponse<PropertyResponseDTO>> create(@RequestBody Property property) {
        try {
            if (property == null) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Property payload cannot be null"));
            }

            // Resolve authenticated user if ownerId is missing
            User currentUser = currentUserService.getCurrentUser();
            if (property.getOwnerId() == null || property.getOwnerId() == 0L) {
                if (currentUser != null) {
                    property.setOwnerId(currentUser.getId());
                } else {
                    System.err.println("Property creation rejected: Authentication required / ownerId missing");
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(new ApiResponse<>(false, null, "Authentication required to create property."));
                }
            } else if (currentUser != null && !currentUser.getId().equals(property.getOwnerId()) && !currentUserService.isAdmin(currentUser)) {
                System.err.println("Property creation rejected: User " + currentUser.getId() + " attempted to create property for ownerId=" + property.getOwnerId());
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
            if (property.getRegion() == null || property.getRegion().isBlank() ||
                property.getDistrict() == null || property.getDistrict().isBlank() ||
                property.getMtaa() == null || property.getMtaa().isBlank()) {
                return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Region, District, and Mtaa are required for building property."));
            }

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
                System.err.println("Property save failed: Database flush returned null ID for ownerId=" + property.getOwnerId());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(new ApiResponse<>(false, null, "Database failed to commit property record."));
            }

            if (saved.getUnits() != null && !saved.getUnits().isEmpty()) {
                for (Room unit : saved.getUnits()) {
                    unit.setPropertyId(saved.getId());
                }
                roomRepository.saveAllAndFlush(saved.getUnits());
            }

            System.out.println("Property " + saved.getId() + " created and committed with " + (saved.getUnits() != null ? saved.getUnits().size() : 0) + " units for ownerId=" + saved.getOwnerId());
            return ResponseEntity.ok(new ApiResponse<>(true, PropertyResponseDTO.fromEntity(saved, owner), "Property created successfully"));

        } catch (Exception e) {
            Throwable rootCause = e;
            while (rootCause.getCause() != null && rootCause.getCause() != rootCause) {
                rootCause = rootCause.getCause();
            }
            System.err.println("ERROR CREATING PROPERTY (Owner ID: " + (property != null ? property.getOwnerId() : "null") + ", Title: '" + (property != null ? property.getTitle() : "null") + "'): " + e.getClass().getName() + " - " + e.getMessage());
            System.err.println("Root cause: " + rootCause.getClass().getName() + " - " + rootCause.getMessage());
            e.printStackTrace();

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, null, "Failed to create property: " + rootCause.getMessage()));
        }
    }

    @PostMapping("/{propertyId}/sync-shared-media")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> syncSharedMedia(
            @PathVariable Long propertyId,
            @RequestParam Long sourceUnitId) {
        User currentUser = currentUserService.getCurrentUser();
        Long currentUserId = currentUser != null ? currentUser.getId() : null;

        try {
            Room source = roomRepository.findById(sourceUnitId).orElse(null);
            if (source == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, null, "Source unit not found with id: " + sourceUnitId));
            }

            if (propertyId != null) {
                List<Room> units = roomRepository.findByPropertyId(propertyId);
                boolean hasImages = source.getImages() != null && !source.getImages().isEmpty();
                boolean hasVideo = source.getVideoUrl() != null && !source.getVideoUrl().isBlank();

                if (hasImages || hasVideo) {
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
            System.out.println("Shared media synced for property " + propertyId + " from sourceUnitId=" + sourceUnitId + " by user " + currentUserId);
            return ResponseEntity.ok(new ApiResponse<>(true, null, "Shared media synced across units"));
        } catch (Exception e) {
            System.err.println("ERROR SYNCING SHARED MEDIA for property " + propertyId + " (User ID: " + currentUserId + "): " + e.getClass().getName() + " - " + e.getMessage());
            return ResponseEntity.internalServerError().body(new ApiResponse<>(false, null, "Failed to sync shared media: " + e.getMessage()));
        }
    }

    @GetMapping("/owner/{ownerId}")
    public ResponseEntity<ApiResponse<List<PropertyResponseDTO>>> getByOwner(@PathVariable Long ownerId) {
        return ResponseEntity.ok(new ApiResponse<>(true, toDTOList(repository.findByOwnerId(ownerId)), "Owner properties retrieved"));
    }
}
