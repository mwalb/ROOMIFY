package com.ROOMIFY.Roomify.dto;

import com.ROOMIFY.Roomify.model.Property;
import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class PropertyResponseDTO {

    private Long id;
    private String title;
    private String description;
    private String address;
    private double latitude;
    private double longitude;
    private Long ownerId;
    private String ownerName;
    private String contactPhone;
    private String contactEmail;
    private String propertyType;
    private String region;
    private String district;
    private String mtaa;
    private Double distanceFromRoad;
    private Integer rentAdvanceMonths;
    private Boolean hasViewingFee;
    private Double facilitationFee;
    private Boolean ownerAuthorized;
    private String status;
    private boolean hasVideo;
    private boolean hasContract;
    private String videoUrl;
    private String contractUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<Room> units = new ArrayList<>();
    private List<String> images = new ArrayList<>();
    private List<String> amenities = new ArrayList<>();
    private List<String> rules = new ArrayList<>();

    // Calculated building availability metrics
    private int totalUnits;
    private int availableUnitsCount;
    private int reservedUnitsCount;
    private int rentedUnitsCount;
    private int pendingUnitsCount;

    public PropertyResponseDTO() {}

    public static PropertyResponseDTO fromEntity(Property p, User owner) {
        List<Room> unitList = p.getUnits() != null ? p.getUnits() : new ArrayList<>();
        return fromEntity(p, owner, unitList);
    }

    public static PropertyResponseDTO fromEntity(Property p, User owner, List<Room> filteredUnits) {
        PropertyResponseDTO dto = new PropertyResponseDTO();
        dto.setId(p.getId());
        dto.setTitle(p.getTitle());
        dto.setDescription(p.getDescription());
        dto.setAddress(p.getAddress());
        dto.setLatitude(p.getLatitude());
        dto.setLongitude(p.getLongitude());
        dto.setOwnerId(p.getOwnerId());
        dto.setPropertyType(p.getPropertyType());
        dto.setRegion(p.getRegion());
        dto.setDistrict(p.getDistrict());
        dto.setMtaa(p.getMtaa());
        dto.setDistanceFromRoad(p.getDistanceFromRoad());
        dto.setRentAdvanceMonths(p.getRentAdvanceMonths());
        dto.setHasViewingFee(p.getHasViewingFee());
        dto.setFacilitationFee(p.getFacilitationFee());
        dto.setOwnerAuthorized(p.getOwnerAuthorized());
        dto.setStatus(p.getStatus());
        dto.setHasVideo(p.isHasVideo());
        dto.setHasContract(p.isHasContract());
        dto.setVideoUrl(p.getVideoUrl());
        dto.setContractUrl(p.getContractUrl());
        dto.setCreatedAt(p.getCreatedAt());
        dto.setUpdatedAt(p.getUpdatedAt());

        List<Room> unitList = filteredUnits != null ? new ArrayList<>(filteredUnits) : new ArrayList<>();
        dto.setUnits(unitList);
        dto.setImages(p.getImages() != null ? new ArrayList<>(p.getImages()) : new ArrayList<>());
        dto.setAmenities(p.getAmenities() != null ? new ArrayList<>(p.getAmenities()) : new ArrayList<>());
        dto.setRules(p.getRules() != null ? new ArrayList<>(p.getRules()) : new ArrayList<>());

        // Automatic availability calculation from visible unit records
        dto.setTotalUnits(unitList.size());
        int availableCount = 0;
        int reservedCount = 0;
        int rentedCount = 0;
        int pendingCount = 0;

        for (Room unit : unitList) {
            String st = unit.getStatus() != null ? unit.getStatus().trim().toUpperCase() : "AVAILABLE";
            if ("AVAILABLE".equals(st) && unit.isAvailable()) {
                availableCount++;
            } else if ("RESERVED".equals(st)) {
                reservedCount++;
            } else if ("RENTED".equals(st)) {
                rentedCount++;
            } else if ("PENDING".equals(st)) {
                pendingCount++;
            } else if (unit.isAvailable()) {
                availableCount++;
            }
        }

        dto.setAvailableUnitsCount(availableCount);
        dto.setReservedUnitsCount(reservedCount);
        dto.setRentedUnitsCount(rentedCount);
        dto.setPendingUnitsCount(pendingCount);

        // Obey 3NF: Resolve landlord contact dynamically from User table
        if (owner != null) {
            dto.setOwnerName(owner.getName());
            dto.setContactPhone(owner.getPhone());
            dto.setContactEmail(owner.getEmail());
        } else {
            dto.setOwnerName(p.getOwnerName());
            dto.setContactPhone(p.getContactPhone());
            dto.setContactEmail(p.getContactEmail());
        }

        return dto;
    }
}
