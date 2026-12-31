package com.ROOMIFY.Roomify.dto;

import com.ROOMIFY.Roomify.model.Shop;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Getter
@Setter
public class ShopResponseDTO {

    private Long id;
    private String name;
    private String description;
    private String address;
    private double latitude;
    private double longitude;

    private String contactPhone;
    private String whatsappPhone;
    private String contactEmail;
    private String websiteUrl;
    private String sellerCategory;

    private Long ownerId;

    private boolean verified;
    private String sellerPlan;
    private LocalDateTime planExpiresAt;
    private int listingQuota;

    private boolean deliveryAvailable;
    private boolean storePickup;
    private String deliveryTerms;
    private String openingHours;
    private String payoutProvider;
    private String payoutPhone;
    private String payoutName;
    private String tinNumber;
    private String mtaa;
    private boolean freeDelivery;
    private boolean assemblyIncluded;
    private boolean payOnDelivery;
    private boolean installmentsAccepted;
    private double rating;
    private int ratingCount;

    private long viewsCount;
    private long whatsappClicks;
    private long callClicks;
    private long inquiriesCount;

    private List<String> images = new ArrayList<>();
    private List<String> portfolioImages = new ArrayList<>();

    private String logoUrl;
    private String videoUrl;
    private boolean hasVideo;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ShopResponseDTO() {}

    public static ShopResponseDTO fromEntity(Shop s) {
        if (s == null) return null;

        ShopResponseDTO dto = new ShopResponseDTO();
        dto.setId(s.getId());
        dto.setName(s.getName() != null ? s.getName() : "");
        dto.setDescription(s.getDescription() != null ? s.getDescription() : "");
        dto.setAddress(s.getAddress());
        dto.setLatitude(s.getLatitude());
        dto.setLongitude(s.getLongitude());

        dto.setContactPhone(s.getContactPhone());
        dto.setWhatsappPhone(s.getWhatsappPhone() != null && !s.getWhatsappPhone().isBlank()
                ? s.getWhatsappPhone() : s.getContactPhone());
        dto.setContactEmail(s.getContactEmail());
        dto.setWebsiteUrl(s.getWebsiteUrl());
        dto.setSellerCategory(s.getSellerCategory() != null && !s.getSellerCategory().isBlank()
                ? s.getSellerCategory() : "Furniture");

        dto.setOwnerId(s.getOwnerId());

        dto.setVerified(s.isVerified());
        dto.setSellerPlan(s.getSellerPlan() != null && !s.getSellerPlan().isBlank()
                ? s.getSellerPlan() : "FREE_TIER");
        dto.setPlanExpiresAt(s.getPlanExpiresAt());
        dto.setListingQuota(s.getListingQuota());

        dto.setDeliveryAvailable(s.isDeliveryAvailable());
        dto.setStorePickup(s.isStorePickup());
        dto.setDeliveryTerms(s.getDeliveryTerms());
        dto.setOpeningHours(s.getOpeningHours());
        dto.setPayoutProvider(s.getPayoutProvider());
        dto.setPayoutPhone(s.getPayoutPhone());
        dto.setPayoutName(s.getPayoutName());
        dto.setTinNumber(s.getTinNumber());
        dto.setMtaa(s.getMtaa());
        dto.setFreeDelivery(s.isFreeDelivery());
        dto.setAssemblyIncluded(s.isAssemblyIncluded());
        dto.setPayOnDelivery(s.isPayOnDelivery());
        dto.setInstallmentsAccepted(s.isInstallmentsAccepted());
        dto.setRating(s.getRating());
        dto.setRatingCount(s.getRatingCount());

        dto.setViewsCount(s.getViewsCount());
        dto.setWhatsappClicks(s.getWhatsappClicks());
        dto.setCallClicks(s.getCallClicks());
        dto.setInquiriesCount(s.getInquiriesCount());

        dto.setImages(s.getImages() != null
                ? s.getImages().stream().filter(Objects::nonNull).collect(Collectors.toCollection(ArrayList::new))
                : new ArrayList<>());
        dto.setPortfolioImages(s.getPortfolioImages() != null
                ? s.getPortfolioImages().stream().filter(Objects::nonNull).collect(Collectors.toCollection(ArrayList::new))
                : new ArrayList<>());

        dto.setLogoUrl(s.getLogoUrl());
        dto.setVideoUrl(s.getVideoUrl());
        dto.setHasVideo(s.isHasVideo());

        dto.setCreatedAt(s.getCreatedAt());
        dto.setUpdatedAt(s.getUpdatedAt());

        return dto;
    }
}
