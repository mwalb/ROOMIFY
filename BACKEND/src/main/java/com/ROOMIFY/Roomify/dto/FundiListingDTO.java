package com.ROOMIFY.Roomify.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class FundiListingDTO {
    private Long shopId;
    private Long fundiUserId;
    private String name;
    private String category;
    private String description;
    private String address;
    private double latitude;
    private double longitude;
    private String contactPhone;
    private String whatsappPhone;
    private String logoUrl;
    private List<String> images = new ArrayList<>();
    private boolean verified;
    private double rating;
    private int ratingCount;
    private Double distanceKm;
    private List<RateCardItemDTO> rateCards = new ArrayList<>();

    @Getter
    @Setter
    public static class RateCardItemDTO {
        private Long id;
        private String title;
        private String description;
        private double price;
        private String category;

        public RateCardItemDTO() {}

        public RateCardItemDTO(Long id, String title, String description, double price, String category) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.price = price;
            this.category = category;
        }
    }
}
