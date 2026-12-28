package com.ROOMIFY.Roomify.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "market_orders")
@Getter
@Setter
public class MarketOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "item_type", nullable = false)
    private String itemType; // "PRODUCT" or "MOVE_IN_KIT"

    @Column(name = "item_id")
    private String itemId;

    @Column(name = "item_title", nullable = false)
    private String itemTitle;

    @Column(name = "supplier_name")
    private String supplierName;

    @Column(name = "supplier_phone")
    private String supplierPhone;

    @Column(nullable = false)
    private Integer quantity = 1;

    @Column(name = "unit_price_tzs", nullable = false)
    private Double unitPriceTzs;

    @Column(name = "total_price_tzs", nullable = false)
    private Double totalPriceTzs;

    @Column(name = "buyer_name", nullable = false)
    private String buyerName;

    @Column(name = "buyer_phone", nullable = false)
    private String buyerPhone;

    @Column(name = "delivery_area", nullable = false)
    private String deliveryArea;

    @Column(name = "delivery_note", length = 500)
    private String deliveryNote;

    @Column(nullable = false)
    private String status = "PENDING_PAYMENT"; // PENDING_PAYMENT, PAID, PAYMENT_FAILED, CANCELLED

    @Column(name = "payment_provider")
    private String paymentProvider;

    @Column(name = "payment_phone")
    private String paymentPhone;

    @Column(name = "reference_number")
    private String referenceNumber;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (status == null) status = "PENDING_PAYMENT";
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
