package com.ROOMIFY.Roomify.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Entity
@Table(name = "rooms", indexes = {
    @Index(name = "idx_rooms_property_type", columnList = "property_type"),
    @Index(name = "idx_rooms_category", columnList = "category"),
    @Index(name = "idx_rooms_region", columnList = "region"),
    @Index(name = "idx_rooms_district", columnList = "district"),
    @Index(name = "idx_rooms_mtaa", columnList = "mtaa"),
    @Index(name = "idx_rooms_price", columnList = "price"),
    @Index(name = "idx_rooms_status", columnList = "status"),
    @Index(name = "idx_rooms_is_available", columnList = "is_available"),
    @Index(name = "idx_rooms_posted_by", columnList = "posted_by"),
    @Index(name = "idx_rooms_composite_search", columnList = "property_type, region, district, is_available"),
    @Index(name = "idx_rooms_spatial_coords", columnList = "latitude, longitude"),
    @Index(name = "idx_rooms_spatial_active", columnList = "latitude, longitude, status, is_available")
})
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "property_type")
    private String propertyType;

    private double price;
    private double latitude;
    private double longitude;
    private String address;

    @Column(name = "posted_by")
    private Long postedBy; // Maps to BIGINT, stores user ID

    @Column(name = "owner_name")
    private String ownerName;

    @Column(name = "contact_phone")
    private String contactPhone;

    @Column(name = "contact_email")
    private String contactEmail;

    @Column(name = "rooms_count")
    private int roomsCount;

    @Column(name = "bathrooms_count")
    private int bathroomsCount;

    private double area;
    private String status;

    @Column(name = "is_available")
    @JsonProperty("isAvailable")
    private boolean isAvailable;

    @Column(name = "max_guests")
    private Integer maxGuests = 1;

    @Column(name = "bookings_count")
    private int bookingsCount;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "has_video")
    private boolean hasVideo;

    @Column(name = "has_contract")
    private boolean hasContract;

    @Column(name = "video_url")
    private String videoUrl;

    @Column(name = "contract_url")
    private String contractUrl;

    @Column(name = "image_count")
    private int imageCount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "property_id")
    @JsonIgnore
    private Property property;

    @Column(name = "property_id", insertable = false, updatable = false)
    private Long propertyId;

    @Column(name = "floor_number")
    private Integer floorNumber;

    @Column(name = "unit_number")
    private String unitNumber;

    // ==================== TANZANIA LOCAL TERMS & INFRASTRUCTURE (3NF ATTRIBUTES) ====================

    @Column(name = "rent_advance_months")
    private Integer rentAdvanceMonths = 6; // e.g. 1 (Monthly), 3, 6, 12 months advance

    @Column(name = "road_condition")
    private String roadCondition = "LAMI"; // "LAMI" (Tarmac), "CHANGARAWE" (Gravel/All-Weather), "VUMBI" (Dirt Road)

    @Column(name = "is_flood_safe")
    private Boolean isFloodSafe = true; // Flood-safe elevated area (Eneo Halituami Maji)

    @Column(name = "nearest_campus")
    private String nearestCampus; // e.g. "UDSM", "IFM", "CBE", "DIT", "Ardhi", "UDOM"

    @Column(name = "campus_distance_minutes")
    private Integer campusDistanceMinutes; // Walking / transit time to campus

    // ==================== DYNAMIC PROPERTY POSTING WIZARD FIELDS ====================

    @Column(name = "category")
    private String category; // Single Room, Self-Contained, Room & Sitting Room, Apartment, House, Office / Frame

    @Column(name = "region")
    private String region;

    @Column(name = "district")
    private String district;

    @Column(name = "mtaa")
    private String mtaa;

    @Column(name = "distance_from_road")
    private Double distanceFromRoad = 0.0; // Distance in meters from nearest/main road

    @Column(name = "has_viewing_fee")
    private Boolean hasViewingFee = false;

    @Column(name = "owner_authorized")
    private Boolean ownerAuthorized = false;

    @Convert(converter = JsonMapConverter.class)
    @Column(name = "constraints", columnDefinition = "TEXT")
    private Map<String, Object> constraints = new HashMap<>();


    // ==================== DALALI (AGENT) & LISTING TYPE FIELDS ====================

    @Column(name = "listing_type")
    private String listingType = "DIRECT_BY_OWNER"; // "DIRECT_BY_OWNER" or "DALALI_VERIFIED"

    @Column(name = "facilitation_fee")
    private Double facilitationFee = 0.0;

    @Column(name = "dalali_id")
    private Long dalaliId;

    @Column(name = "dalali_name")
    private String dalaliName;

    @Column(name = "commission")
    private Double commission = 0.0;

    @Column(name = "commission_rate")
    private Double commissionRate = 0.0;

    @Column(name = "featured")
    private boolean featured = false;

    @Column(name = "promoted")
    private boolean promoted = false;

    @Column(name = "view_count")
    private Integer viewCount = 0;

    @Column(name = "interested_count")
    private Integer interestedCount = 0;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "rented_at")
    private LocalDateTime rentedAt;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Column(name = "verification_status")
    @Enumerated(EnumType.STRING)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "verified_by")
    private Long verifiedBy;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "room_neighbourhood_places", joinColumns = @JoinColumn(name = "room_id"))
    @Column(name = "place")
    private List<String> neighbourhoodPlaces = new ArrayList<>();

    // ==================== RELATIONSHIPS ====================

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dalali_id", insertable = false, updatable = false)
    private User dalali;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "room_amenities", joinColumns = @JoinColumn(name = "room_id"))
    @Column(name = "amenity")
    private List<String> amenities = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "room_rules", joinColumns = @JoinColumn(name = "room_id"))
    @Column(name = "rule")
    private List<String> rules = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "room_images", joinColumns = @JoinColumn(name = "room_id"))
    @Column(name = "image")
    private List<String> images = new ArrayList<>();

    // ==================== CONSTRUCTORS ====================

    public Room() {
        this.isAvailable = true;
        this.status = "AVAILABLE";
        this.bookingsCount = 0;
        this.viewCount = 0;
        this.interestedCount = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.roomsCount = 1;
        this.bathroomsCount = 1;
        this.imageCount = 0;
        this.hasVideo = false;
        this.hasContract = false;
        this.featured = false;
        this.promoted = false;
        this.commission = 0.0;
        this.commissionRate = 0.0;
    }

    // ==================== DALALI CONSTRUCTOR ====================

    public Room(String title, String description, double price, String address,
                Long postedBy, Long dalaliId, String dalaliName, double commissionRate) {
        this();
        this.title = title;
        this.description = description;
        this.price = price;
        this.address = address;
        this.postedBy = postedBy;
        this.dalaliId = dalaliId;
        this.dalaliName = dalaliName;
        this.commissionRate = commissionRate;
        this.commission = price * (commissionRate / 100);
        this.status = "PENDING"; // Properties listed by dalali need approval
        this.isAvailable = true;
    }

    // ==================== HELPER METHODS ====================

    @Transient
    public boolean isPending() {
        return "PENDING".equalsIgnoreCase(status);
    }

    @Transient
    public boolean isRoomAvailable() {
        return "AVAILABLE".equalsIgnoreCase(status);
    }

    @Transient
    public boolean isRented() {
        return "RENTED".equalsIgnoreCase(status);
    }

    @Transient
    public boolean isRejected() {
        return "REJECTED".equalsIgnoreCase(status);
    }

    @Transient
    public String getStatusBadge() {
        if (isRoomAvailable()) return "✓ Available";
        if (isPending()) return "⏳ Pending";
        if (isRented()) return "✓ Rented";
        if (isRejected()) return "✗ Rejected";
        return status;
    }
    @Transient
    public String getFormattedPrice() {
        return String.format("TZS %,.0f", price);
    }

    @Transient
    public String getFormattedPriceMonthly() {
        return getFormattedPrice() + "/month";
    }

    @Transient
    public String getCommissionFormatted() {
        if (commission == null) {
            return "TZS 0";
        }
        return String.format("TZS %,.0f", commission);
    }






    @Transient
    public String getLocation() {
        return this.address;
    }

    public void setLocation(String location) {
        this.address = location;
    }

    @Transient
    public String getLocationSummary() {
        if (address != null && !address.isEmpty()) {
            String[] parts = address.split(",");
            return parts[0].trim();
        }
        return "Location not specified";
    }

    @Transient
    public String getBookingsText() {
        if (bookingsCount == 0) {
            return "No bookings yet";
        } else if (bookingsCount == 1) {
            return "1 interested tenant";
        } else {
            return bookingsCount + " interested tenants";
        }
    }

    @Transient
    public String getFirstImageUrl() {
        return (images != null && !images.isEmpty()) ? images.get(0) : null;
    }

    @Transient
    public void calculateCommission() {
        if (commissionRate > 0 && price > 0) {
            this.commission = price * (commissionRate / 100);
        }
    }

    @Transient
    public void incrementViewCount() {
        this.viewCount++;
    }

    @Transient
    public void incrementInterestedCount() {
        this.interestedCount++;
    }

    @Transient
    public void markAsRented() {
        this.status = "RENTED";
        this.isAvailable = false;
        this.rentedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @Transient
    public void markAsAvailable() {
        this.status = "AVAILABLE";
        this.isAvailable = true;
        this.updatedAt = LocalDateTime.now();
    }

    @Transient
    public void approve() {
        this.status = "AVAILABLE";
        this.isAvailable = true;
        this.verificationStatus = VerificationStatus.VERIFIED;
        this.rejectionReason = null;
        this.verifiedAt = LocalDateTime.now();
        this.approvedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @Transient
    public void reject(String reason) {
        this.status = "REJECTED";
        this.isAvailable = false;
        this.verificationStatus = VerificationStatus.REJECTED;
        this.rejectionReason = reason;
        this.updatedAt = LocalDateTime.now();
    }

    @Transient
    public boolean isVerified() {
        return VerificationStatus.VERIFIED.equals(verificationStatus);
    }

    @Transient
    public String getPropertySummary() {
        StringBuilder sb = new StringBuilder();
        if (roomsCount > 0) sb.append(roomsCount).append(" bed");
        if (bathroomsCount > 0) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append(bathroomsCount).append(" bath");
        }
        if (area > 0) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append(String.format("%.0f", area)).append(" m²");
        }
        return sb.toString();
    }

    public String getCategory() {
        return category != null && !category.isBlank() ? category : propertyType;
    }

    public void setCategory(String category) {
        this.category = category;
        if (this.propertyType == null || this.propertyType.isBlank() || "Studio".equalsIgnoreCase(this.propertyType)) {
            this.propertyType = category;
        }
    }

    public String getPropertyType() {
        return propertyType != null && !propertyType.isBlank() ? propertyType : category;
    }

    public void setPropertyType(String propertyType) {
        this.propertyType = propertyType;
        if (this.category == null || this.category.isBlank()) {
            this.category = propertyType;
        }
    }

    public Long getPropertyId() {
        if (propertyId != null) {
            return propertyId;
        }
        try {
            return property != null ? property.getId() : null;
        } catch (Exception e) {
            return null;
        }
    }

    public Map<String, Object> getConstraints() {
        return constraints != null ? constraints : new HashMap<>();
    }

    @SuppressWarnings("unchecked")
    @JsonProperty("constraints")
    public void setConstraints(Object value) {
        if (value instanceof Map) {
            this.constraints = (Map<String, Object>) value;
        } else if (value instanceof String) {
            try {
                this.constraints = new ObjectMapper().readValue((String) value, new TypeReference<Map<String, Object>>() {});
            } catch (Exception e) {
                this.constraints = new HashMap<>();
            }
        } else {
            this.constraints = new HashMap<>();
        }
    }
}