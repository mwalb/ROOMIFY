package com.ROOMIFY.Roomify.dto;

import com.ROOMIFY.Roomify.model.ServiceRequest;
import com.ROOMIFY.Roomify.model.Shop;
import com.ROOMIFY.Roomify.model.User;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ServiceRequestDTO {
    private Long id;
    private Long clientUserId;
    private Long fundiUserId;
    private Long shopId;
    private String serviceCategory;
    private String description;
    private String address;
    private Double latitude;
    private Double longitude;
    private String preferredDate;
    private List<String> photoUrls = new ArrayList<>();
    private String status;
    private Double quotedPrice;
    private Double agreedPrice;
    private String counterOfferNote;
    private String declineReason;
    private String quickRequestGroupId;
    private boolean clientConfirmed;
    private Integer rating;
    private String ratingComment;
    private LocalDateTime ratedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;

    // Enriched display metadata
    private String clientName;
    private String clientPhone;
    private String fundiName;
    private String fundiPhone;
    private String fundiWhatsappPhone;
    private String shopName;
    private boolean fundiVerified;
    private double fundiRating;
    private int fundiRatingCount;

    public static ServiceRequestDTO fromEntity(ServiceRequest entity, User client, User fundi, Shop shop) {
        ServiceRequestDTO dto = new ServiceRequestDTO();
        dto.setId(entity.getId());
        dto.setClientUserId(entity.getClientUserId());
        dto.setFundiUserId(entity.getFundiUserId());
        dto.setShopId(entity.getShopId());
        dto.setServiceCategory(entity.getServiceCategory());
        dto.setDescription(entity.getDescription());
        dto.setAddress(entity.getAddress());
        dto.setLatitude(entity.getLatitude());
        dto.setLongitude(entity.getLongitude());
        dto.setPreferredDate(entity.getPreferredDate());
        dto.setPhotoUrls(entity.getPhotoUrls() != null ? new ArrayList<>(entity.getPhotoUrls()) : new ArrayList<>());
        dto.setStatus(entity.getStatus() != null ? entity.getStatus().name() : "REQUESTED");
        dto.setQuotedPrice(entity.getQuotedPrice());
        dto.setAgreedPrice(entity.getAgreedPrice());
        dto.setCounterOfferNote(entity.getCounterOfferNote());
        dto.setDeclineReason(entity.getDeclineReason());
        dto.setQuickRequestGroupId(entity.getQuickRequestGroupId());
        dto.setClientConfirmed(entity.isClientConfirmed());
        dto.setRating(entity.getRating());
        dto.setRatingComment(entity.getRatingComment());
        dto.setRatedAt(entity.getRatedAt());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        dto.setCompletedAt(entity.getCompletedAt());

        if (client != null) {
            dto.setClientName(client.getName());
            dto.setClientPhone(client.getPhone());
        }
        if (fundi != null) {
            dto.setFundiName(fundi.getName());
            dto.setFundiPhone(fundi.getPhone());
        }
        if (shop != null) {
            dto.setShopName(shop.getName());
            if (dto.getFundiName() == null || dto.getFundiName().isBlank()) {
                dto.setFundiName(shop.getName());
            }
            if (shop.getContactPhone() != null && !shop.getContactPhone().isBlank()) {
                dto.setFundiPhone(shop.getContactPhone());
            }
            dto.setFundiWhatsappPhone(
                    shop.getWhatsappPhone() != null && !shop.getWhatsappPhone().isBlank()
                            ? shop.getWhatsappPhone()
                            : dto.getFundiPhone()
            );
            dto.setFundiVerified(shop.isVerified() || (fundi != null && fundi.isVerified()));
            dto.setFundiRating(shop.getRating());
            dto.setFundiRatingCount(shop.getRatingCount());
        } else if (fundi != null) {
            dto.setFundiWhatsappPhone(fundi.getPhone());
            dto.setFundiVerified(fundi.isVerified());
            dto.setFundiRating(fundi.getRating() != null ? fundi.getRating() : 0.0);
        }
        return dto;
    }
}
