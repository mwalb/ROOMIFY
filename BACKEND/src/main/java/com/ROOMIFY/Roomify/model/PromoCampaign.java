package com.ROOMIFY.Roomify.model;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "promo_campaigns")
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class PromoCampaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 500)
    private String subtitle;

    @Column(name = "badge_text", length = 80)
    private String badgeText;

    @Column(name = "cta_label", length = 80)
    private String ctaLabel;

    @Column(name = "target_route", length = 120)
    private String targetRoute;

    @Column(name = "target_category", length = 120)
    private String targetCategory;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "theme_key", nullable = false, length = 60)
    private String themeKey = "CUSTOM"; // CHRISTMAS, NEW_YEAR, EID, VALENTINE, STUDENT_INTAKE, BLACK_FRIDAY, CUSTOM

    @Column(name = "primary_hex", length = 20)
    private String primaryHex;

    @Column(name = "accent_hex", length = 20)
    private String accentHex;

    @Column(nullable = false, length = 60)
    private String placement = "ALL"; // ALL, SPLASH, FURNITURE_MARKET, TENANT_DASHBOARD, HOME_SIDEBAR

    @Column(name = "recurrence_type", nullable = false, length = 40)
    private String recurrenceType = "NONE"; // NONE, ANNUAL_FIXED_DATE

    @Column(name = "start_month_day", length = 5)
    private String startMonthDay; // MM-dd

    @Column(name = "end_month_day", length = 5)
    private String endMonthDay; // MM-dd

    @Column(name = "start_at")
    private LocalDateTime startAt;

    @Column(name = "end_at")
    private LocalDateTime endAt;

    private int priority = 10;

    private boolean active = true;

    @Column(name = "impressions_count")
    private long impressionsCount = 0;

    @Column(name = "clicks_count")
    private long clicksCount = 0;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public PromoCampaign() {}
}
