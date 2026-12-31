package com.ROOMIFY.Roomify.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MarketMapMarkerDTO {

    private String id;
    private String type; // "SHOP", "FUNDI", "ITEM"
    private String name;
    private String category;
    private String area;
    private double latitude;
    private double longitude;
    private double price;
    private int productCount;
    private boolean verified;
    private boolean boosted;
    private String imageUrl;
    private Long shopId;
    private Long sellerUserId;
    private String sellerName;
    private String contactPhone;
    private String whatsappPhone;
    private String supplyType;
    private String priceMode = "FIXED";
    private String mtaa;
    private boolean freeDelivery;
    private boolean payOnDelivery;
    private boolean installmentsAccepted;
    private boolean physicalLocationVerified;

    public MarketMapMarkerDTO() {}
}
