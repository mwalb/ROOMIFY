package com.ROOMIFY.Roomify.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomMapMarkerDto {
    private String id;                 // Stable marker ID e.g. "room_101", "building_12", "cluster_-6.8_39.2"
    private Double latitude;
    private Double longitude;
    private Double startingRent;
    private String category;
    private Integer availableUnitCount;
    private Integer inProcessUnitCount;
    private Integer rentedUnitCount;
    private String status;             // "AVAILABLE", "PENDING" (in process), "RENTED"
    private String markerType;         // "SINGLE", "BUILDING", "CLUSTER"
    private String title;
    private String address;
    private Long roomId;               // Non-null for SINGLE
    private Long buildingId;           // Non-null for BUILDING or if property associated
    private List<Long> roomIds;        // List of matching room IDs in this building or cluster
}
