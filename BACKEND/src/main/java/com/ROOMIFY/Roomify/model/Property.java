package com.ROOMIFY.Roomify.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "properties")
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class Property {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;
    private String address;
    private double latitude;
    private double longitude;

    @Column(name = "owner_id")
    private Long ownerId;

    @Column(name = "owner_name")
    private String ownerName;

    @Column(name = "contact_phone")
    private String contactPhone;

    @Column(name = "contact_email")
    private String contactEmail;

    @Column(name = "property_type")
    private String propertyType; // BUILDING, SINGLE_ROOM, HOUSE, etc.

    @Column(name = "region")
    private String region;

    @Column(name = "district")
    private String district;

    @Column(name = "mtaa")
    private String mtaa;

    @Column(name = "distance_from_road")
    private Double distanceFromRoad = 0.0;

    @Column(name = "rent_advance_months")
    private Integer rentAdvanceMonths = 6;

    @Column(name = "has_viewing_fee")
    private Boolean hasViewingFee = false;

    @Column(name = "facilitation_fee")
    private Double facilitationFee = 0.0;

    @Column(name = "owner_authorized")
    private Boolean ownerAuthorized = false;

    @Column(name = "status")
    private String status = "AVAILABLE";

    @Column(name = "has_video")
    private boolean hasVideo;

    @Column(name = "has_contract")
    private boolean hasContract;

    @Column(name = "video_url")
    private String videoUrl;

    @Column(name = "contract_url")
    private String contractUrl;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @OneToMany(mappedBy = "property", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Room> units = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "property_images", joinColumns = @JoinColumn(name = "property_id"))
    @Column(name = "image")
    private List<String> images = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "property_amenities", joinColumns = @JoinColumn(name = "property_id"))
    @Column(name = "amenity")
    private List<String> amenities = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "property_rules", joinColumns = @JoinColumn(name = "property_id"))
    @Column(name = "rule")
    private List<String> rules = new ArrayList<>();

    public Property() {}
}
