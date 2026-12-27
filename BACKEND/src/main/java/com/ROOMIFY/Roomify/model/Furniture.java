package com.ROOMIFY.Roomify.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "furniture")
@Getter
@Setter
public class Furniture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    private double price;
    private String category;
    private String conditionStatus; // NEW, USED

    private String supplyType; // READY_MADE, CUSTOM_FUNDI, USED_MOVING_OUT
    private String leadTime;
    private String materialType;
    private String priceMode = "FIXED"; // FIXED, NEGOTIABLE, STARTING_FROM
    private String mtaa;
    private String deliveryMode = "BUYER_COVERS"; // FREE_DELIVERY, BUYER_COVERS
    private boolean assemblyIncluded = false;
    private String recommendedTransport; // BAJAJI, GUTA, KIRIKUU
    private boolean payOnDelivery = false;
    private boolean installmentsAccepted = false;
    
    private Long postedBy;
    private String ownerName;
    private String contactPhone;
    private String whatsappPhone;
    private String contactEmail;
    
    private double latitude;
    private double longitude;
    private String address;
    
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "furniture_images", joinColumns = @JoinColumn(name = "furniture_id"))
    @Column(name = "image")
    private List<String> images = new ArrayList<>();
    
    @Column(name = "shop_id")
    private Long shopId;
    
    private String videoUrl;
    private boolean hasVideo;
    
    private String status = "AVAILABLE"; // AVAILABLE, SOLD, PENDING_PAYMENT, EXPIRED

    private int stockQuantity = 5;

    @Convert(converter = ProductVariantListConverter.class)
    @Column(name = "variants_json", columnDefinition = "TEXT")
    private List<ProductVariant> variants = new ArrayList<>();

    // Monetization & Promotion
    private String promotionStatus = "NONE"; // NONE, PENDING_PAYMENT, FEATURED_BOOSTED, EXPIRED
    private LocalDateTime boostExpiresAt;
    private String paymentReference;

    // Item-level performance analytics
    private long viewsCount = 0;
    private long whatsappClicks = 0;
    private long callClicks = 0;
    private long inquiriesCount = 0;
    
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Furniture() {}

    public boolean isBoosted() {
        if ("FEATURED_BOOSTED".equalsIgnoreCase(promotionStatus)) {
            if (boostExpiresAt != null && LocalDateTime.now().isAfter(boostExpiresAt)) {
                return false;
            }
            return true;
        }
        return false;
    }
}
