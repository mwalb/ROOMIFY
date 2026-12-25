package com.ROOMIFY.Roomify.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(unique = true)
    private String email;

    @JsonIgnore
    private String password;

    private String phone;

    @Column(name = "bio", length = 1000)
    private String bio;

    private String businessName;

    @Enumerated(EnumType.STRING)
    private UserRole role;

    @Column(name = "status")
    private String status = "ACTIVE";

    private boolean emailVerified;
    private String firebaseUid;

    @Column(columnDefinition = "TIMESTAMP")
    private LocalDateTime createdAt;

    @Column(columnDefinition = "TIMESTAMP")
    private LocalDateTime lastLoginAt;

    @Column(name = "welcome_sent")
    private Boolean welcomeSent = false;

    @JsonIgnore
    private String passwordResetToken;

    @JsonIgnore
    @Column(columnDefinition = "TIMESTAMP")
    private LocalDateTime resetTokenExpiry;

    @JsonIgnore
    @Column(name = "reset_attempts")
    private Integer resetAttempts = 0;

    @JsonIgnore
    @Column(name = "phone_otp_hash")
    private String phoneOtpHash;

    @JsonIgnore
    @Column(name = "phone_otp_expiry", columnDefinition = "TIMESTAMP")
    private LocalDateTime phoneOtpExpiry;

    @JsonIgnore
    @Column(name = "phone_otp_attempts")
    private Integer phoneOtpAttempts = 0;

    @JsonIgnore
    @OneToMany(mappedBy = "user")
    private List<Booking> bookings;

    @Column(name = "fcm_token", length = 500)
    private String fcmToken;

    @Column(name = "nida_number")
    private String nidaNumber;

    // ==================== MTENDAJI / MWENYEKITI WA MTAA (LOCAL AUTHORITY) FIELDS ====================

    @Column(name = "local_authority_name")
    private String localAuthorityName;

    @Column(name = "local_authority_phone")
    private String localAuthorityPhone;

    @Column(name = "local_authority_area")
    private String localAuthorityArea;

    @Column(name = "local_authority_village")
    private String localAuthorityVillage;

    @Column(name = "local_authority_ward")
    private String localAuthorityWard;

    @Column(name = "local_authority_district")
    private String localAuthorityDistrict;

    @Column(name = "local_authority_region")
    private String localAuthorityRegion;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    // ==================== DALALI (AGENT) FIELDS ====================

    @Column(name = "license_number")
    private String licenseNumber;

    @Column(name = "location_area")
    private String locationArea;

    @Column(name = "verification_status")
    @Enumerated(EnumType.STRING)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "rating")
    private Double rating = 0.0;

    @Column(name = "total_transactions")
    private Integer totalTransactions = 0;

    @Column(name = "total_commission")
    private Double totalCommission = 0.0;

    @Column(name = "profile_image")
    private String profileImage;

    @Column(name = "id_card_image")
    private String idCardImage;

    @Column(name = "license_image")
    private String licenseImage;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Column(name = "commission_rate")
    private Double commissionRate = 10.0; // Default 10% commission

    @Column(name = "total_properties_sold")
    private Integer totalPropertiesSold = 0;

    @Column(name = "total_views")
    private Integer totalViews = 0;

    @Column(name = "total_interested")
    private Integer totalInterested = 0;

    // ==================== CONSTRUCTORS ====================

    public User() {}

    public User(String name, String email, String password, UserRole role) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.emailVerified = false;
        this.createdAt = LocalDateTime.now();
        this.lastLoginAt = LocalDateTime.now();
    }

    // ==================== DALALI CONSTRUCTOR ====================

    public User(String name, String email, String password, UserRole role,
                String phone, String licenseNumber, String locationArea) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.phone = phone;
        this.licenseNumber = licenseNumber;
        this.locationArea = locationArea;
        this.verificationStatus = VerificationStatus.PENDING;
        this.emailVerified = false;
        this.createdAt = LocalDateTime.now();
        this.lastLoginAt = LocalDateTime.now();
        this.rating = 0.0;
        this.totalTransactions = 0;
        this.totalCommission = 0.0;
        this.commissionRate = 10.0;
    }

    // ==================== HELPER METHODS ====================

    public boolean isVerified() {
        return VerificationStatus.VERIFIED.equals(verificationStatus);
    }

    public boolean isPending() {
        return VerificationStatus.PENDING.equals(verificationStatus);
    }

    public boolean isRejected() {
        return VerificationStatus.REJECTED.equals(verificationStatus);
    }

    public String getFormattedRating() {
        if (rating == null || rating == 0.0) {
            return "New Agent";
        }
        return String.format("%.1f ★", rating);
    }

    public String getFormattedCommission() {
        double amount = totalCommission != null ? totalCommission : 0.0;
        return String.format("TZS %,.0f", amount);
    }

    public void addTransaction(double amount) {
        this.totalTransactions++;
        this.totalCommission += amount;
    }

    public void addView() {
        this.totalViews++;
    }

    public void addInterested() {
        this.totalInterested++;
    }

    // Helper method to convert from long to LocalDateTime if needed
    public void setCreatedAtFromLong(long timestamp) {
        this.createdAt = LocalDateTime.ofEpochSecond(timestamp / 1000, 0, java.time.ZoneOffset.UTC);
    }

    public void setLastLoginAtFromLong(long timestamp) {
        this.lastLoginAt = LocalDateTime.ofEpochSecond(timestamp / 1000, 0, java.time.ZoneOffset.UTC);
    }
}