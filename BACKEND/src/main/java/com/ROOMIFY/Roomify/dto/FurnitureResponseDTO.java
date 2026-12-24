package com.ROOMIFY.Roomify.dto;

import com.ROOMIFY.Roomify.model.Furniture;
import com.ROOMIFY.Roomify.model.ProductVariant;
import com.ROOMIFY.Roomify.model.Shop;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.VerificationStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class FurnitureResponseDTO {

    private Long id;
    private String title;
    private String description;
    private double price;
    private String category;
    private String conditionStatus;

    private Long postedBy;
    private String ownerName;
    private String contactPhone;
    private String whatsappPhone;
    private String contactEmail;

    private double latitude;
    private double longitude;
    private String address;

    private List<String> images = new ArrayList<>();
    private Long shopId;
    private String videoUrl;
    private boolean hasVideo;
    private String status;

    private int stockQuantity = 5;
    private List<ProductVariant> variants = new ArrayList<>();

    private String promotionStatus;
    private LocalDateTime boostExpiresAt;
    private boolean isBoosted;

    private long viewsCount;
    private long whatsappClicks;
    private long callClicks;
    private long inquiriesCount;

    private boolean verifiedSeller;
    private String sellerPlan;

    private LocalDateTime createdAt;

    public FurnitureResponseDTO() {}

    public static FurnitureResponseDTO fromEntity(Furniture f, Shop shop, User user) {
        FurnitureResponseDTO dto = new FurnitureResponseDTO();
        dto.setId(f.getId());
        dto.setTitle(f.getTitle());
        dto.setDescription(f.getDescription());
        dto.setPrice(f.getPrice());
        dto.setCategory(f.getCategory());
        dto.setConditionStatus(f.getConditionStatus());
        dto.setPostedBy(f.getPostedBy());
        dto.setShopId(f.getShopId());
        dto.setVideoUrl(f.getVideoUrl());
        dto.setHasVideo(f.isHasVideo());
        dto.setStatus(f.getStatus());
        dto.setStockQuantity(f.getStockQuantity());
        if (f.getVariants() != null) {
            dto.setVariants(new ArrayList<>(f.getVariants()));
        }

        dto.setPromotionStatus(f.getPromotionStatus());
        dto.setBoostExpiresAt(f.getBoostExpiresAt());
        dto.setBoosted(f.isBoosted());

        dto.setViewsCount(f.getViewsCount());
        dto.setWhatsappClicks(f.getWhatsappClicks());
        dto.setCallClicks(f.getCallClicks());
        dto.setInquiriesCount(f.getInquiriesCount());

        dto.setCreatedAt(f.getCreatedAt());

        if (f.getImages() != null) {
            dto.setImages(new ArrayList<>(f.getImages()));
        }

        if (shop != null) {
            dto.setOwnerName(shop.getName());
            dto.setContactPhone(shop.getContactPhone());
            dto.setWhatsappPhone(shop.getWhatsappPhone() != null && !shop.getWhatsappPhone().isBlank()
                    ? shop.getWhatsappPhone() : shop.getContactPhone());
            dto.setContactEmail(shop.getContactEmail());
            dto.setAddress(shop.getAddress());
            dto.setLatitude(shop.getLatitude());
            dto.setLongitude(shop.getLongitude());
            dto.setVerifiedSeller(shop.isVerified());
            dto.setSellerPlan(shop.getSellerPlan());
        } else {
            if (user != null) {
                dto.setOwnerName(user.getName());
                dto.setContactPhone(f.getContactPhone() != null && !f.getContactPhone().isBlank()
                        ? f.getContactPhone() : user.getPhone());
                dto.setWhatsappPhone(f.getWhatsappPhone() != null && !f.getWhatsappPhone().isBlank()
                        ? f.getWhatsappPhone() : dto.getContactPhone());
                dto.setContactEmail(f.getContactEmail() != null && !f.getContactEmail().isBlank()
                        ? f.getContactEmail() : user.getEmail());
                dto.setVerifiedSeller(VerificationStatus.VERIFIED.equals(user.getVerificationStatus()));
            } else {
                dto.setOwnerName(f.getOwnerName());
                dto.setContactPhone(f.getContactPhone());
                dto.setWhatsappPhone(f.getWhatsappPhone() != null && !f.getWhatsappPhone().isBlank()
                        ? f.getWhatsappPhone() : f.getContactPhone());
                dto.setContactEmail(f.getContactEmail());
                dto.setVerifiedSeller(false);
            }
            dto.setAddress(f.getAddress());
            dto.setLatitude(f.getLatitude());
            dto.setLongitude(f.getLongitude());
            dto.setSellerPlan("FREE_TIER");
        }

        return dto;
    }
}
