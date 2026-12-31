package com.ROOMIFY.Roomify.model;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shops")
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Shop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    private String name;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    private String address;
    private double latitude;
    private double longitude;
    
    private String contactPhone;
    private String whatsappPhone;
    private String contactEmail;
    private String websiteUrl;
    private String sellerCategory; // Furniture, Decor, Flowers & Plants, Lighting, Home Accessories, Fundi / Service
    
    @Column(name = "owner_id")
    private Long ownerId;

    private boolean verified = false;
    private String sellerPlan = "FREE_TIER"; // FREE_TIER, PRO_SHOP
    private LocalDateTime planExpiresAt;
    private int listingQuota = 5;

    private boolean deliveryAvailable = true;
    private boolean storePickup = true;
    @Column(length = 1000)
    private String deliveryTerms;
    @Column(length = 500)
    private String openingHours;
    private String payoutProvider;
    private String payoutPhone;
    private String payoutName;
    private String tinNumber;
    private String mtaa;
    private boolean freeDelivery = false;
    private boolean assemblyIncluded = false;
    private boolean payOnDelivery = false;
    private boolean installmentsAccepted = false;
    private double rating = 0.0;
    private int ratingCount = 0;

    // Seller performance analytics
    private long viewsCount = 0;
    private long whatsappClicks = 0;
    private long callClicks = 0;
    private long inquiriesCount = 0;
    
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "shop_images", joinColumns = @JoinColumn(name = "shop_id"))
    @Column(name = "image")
    private List<String> images = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "shop_portfolio_images", joinColumns = @JoinColumn(name = "shop_id"))
    @Column(name = "image")
    private List<String> portfolioImages = new ArrayList<>();
    
    private String logoUrl;
    private String videoUrl;
    private boolean hasVideo;
    
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Shop() {}
}
