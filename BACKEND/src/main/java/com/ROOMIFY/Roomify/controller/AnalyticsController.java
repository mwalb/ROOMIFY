package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.service.AnalyticsService;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsController.class);

    @Autowired
    private AnalyticsService analyticsService;

    @Autowired
    private CurrentUserService currentUserService;

    @GetMapping("/price-ranges")
    public ResponseEntity<Map<String, Object>> getMostFrequentPriceRanges() {
        return executeScoped(ownerId -> analyticsService.getMostFrequentPriceRanges(ownerId), "price-ranges");
    }

    @GetMapping("/most-booked-areas")
    public ResponseEntity<Map<String, Object>> getMostBookedAreas() {
        return executeScoped(ownerId -> analyticsService.getMostBookedAreas(ownerId), "most-booked-areas");
    }

    @GetMapping("/exact-prices")
    public ResponseEntity<Map<String, Object>> getMostFrequentExactPrices() {
        return executeScoped(ownerId -> analyticsService.getMostFrequentExactPrices(ownerId), "exact-prices");
    }

    @GetMapping("/monthly-trends")
    public ResponseEntity<Map<String, Object>> getMonthlyTrends() {
        return executeScoped(ownerId -> analyticsService.getMonthlyBookingTrends(ownerId), "monthly-trends");
    }

    @GetMapping("/top-rooms")
    public ResponseEntity<Map<String, Object>> getTopRevenueRooms() {
        return executeScoped(ownerId -> analyticsService.getTopRevenueRooms(ownerId), "top-rooms");
    }

    private ResponseEntity<Map<String, Object>> executeScoped(Function<Long, Object> loader, String endpointName) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Authentication required"));
        }
        Long scopeOwnerId = currentUserService.isAdmin(currentUser) ? null : currentUser.getId();
        try {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("scope", scopeOwnerId == null ? "PLATFORM" : "OWNER");
            response.put("data", loader.apply(scopeOwnerId));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to load analytics endpoint '{}' for userId={}: {}",
                    endpointName, currentUser.getId(), e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Unable to compute analytics data");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}
