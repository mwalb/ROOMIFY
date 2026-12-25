package com.ROOMIFY.Roomify.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "service_requests",
    indexes = {
        @Index(name = "idx_service_requests_fundi_status", columnList = "fundi_user_id, status"),
        @Index(name = "idx_service_requests_client_status", columnList = "client_user_id, status"),
        @Index(name = "idx_service_requests_quick_group", columnList = "quick_request_group_id")
    }
)
@Getter
@Setter
public class ServiceRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_user_id", nullable = false)
    private Long clientUserId;

    @Column(name = "fundi_user_id", nullable = false)
    private Long fundiUserId;

    @Column(name = "shop_id")
    private Long shopId;

    @Column(name = "service_category", nullable = false, length = 120)
    private String serviceCategory;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "address", nullable = false, length = 500)
    private String address;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "preferred_date", length = 100)
    private String preferredDate;

    @Convert(converter = StringListConverter.class)
    @Column(name = "photo_urls", columnDefinition = "TEXT")
    private List<String> photoUrls = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ServiceRequestStatus status = ServiceRequestStatus.REQUESTED;

    @Column(name = "quoted_price")
    private Double quotedPrice;

    @Column(name = "agreed_price")
    private Double agreedPrice;

    @Column(name = "counter_offer_note", length = 500)
    private String counterOfferNote;

    @Column(name = "decline_reason", length = 500)
    private String declineReason;

    @Column(name = "quick_request_group_id", length = 64)
    private String quickRequestGroupId;

    @Column(name = "client_confirmed", nullable = false)
    private boolean clientConfirmed = false;

    @Column(name = "rating")
    private Integer rating;

    @Column(name = "rating_comment", columnDefinition = "TEXT")
    private String ratingComment;

    @Column(name = "rated_at")
    private LocalDateTime ratedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public ServiceRequest() {}

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (status == null) status = ServiceRequestStatus.REQUESTED;
        if (photoUrls == null) photoUrls = new ArrayList<>();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
