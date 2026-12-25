package com.ROOMIFY.Roomify.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ServiceRequestCreateRequest {
    private Long fundiUserId;
    private Long shopId;
    private String serviceCategory;
    private String description;
    private String address;
    private Double latitude;
    private Double longitude;
    private String preferredDate;
    private List<String> photoUrls;
    private Double quotedPrice;
    private boolean quickRequest = false;
}
