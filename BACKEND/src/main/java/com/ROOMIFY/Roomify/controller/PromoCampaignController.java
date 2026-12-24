package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.model.PromoCampaign;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.service.AuditService;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import com.ROOMIFY.Roomify.service.PromoCampaignService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@RestController
@CrossOrigin(origins = "*")
public class PromoCampaignController {

    @Autowired
    private PromoCampaignService promoCampaignService;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private AuditService auditService;

    @GetMapping("/api/campaigns/active")
    public ResponseEntity<ApiResponse<List<PromoCampaign>>> getActiveCampaigns(
            @RequestParam(required = false, defaultValue = "ALL") String placement
    ) {
        List<PromoCampaign> active = promoCampaignService.getActiveCampaigns(placement);
        return ResponseEntity.ok(new ApiResponse<>(true, active, "Active promotional campaigns"));
    }

    @PostMapping("/api/campaigns/{id}/track")
    public ResponseEntity<ApiResponse<Void>> trackCampaignEvent(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "impression") String eventType
    ) {
        boolean updated = promoCampaignService.trackEvent(id, eventType);
        if (!updated) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Campaign not found"));
        }
        return ResponseEntity.ok(new ApiResponse<>(true, null, "Tracked"));
    }

    @GetMapping("/api/admin/campaigns")
    public ResponseEntity<ApiResponse<List<PromoCampaign>>> getAllCampaignsForAdmin() {
        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Admin privileges required"));
        }
        return ResponseEntity.ok(new ApiResponse<>(true, promoCampaignService.getAllCampaigns(), "All campaigns"));
    }

    @PostMapping("/api/admin/campaigns")
    public ResponseEntity<ApiResponse<PromoCampaign>> createCampaign(@RequestBody PromoCampaign payload) {
        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Admin privileges required"));
        }
        if (payload == null || payload.getTitle() == null || payload.getTitle().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse<>(false, null, "Campaign title is required"));
        }
        String validationError = validateCampaignDates(payload);
        if (validationError != null) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, validationError));
        }

        payload.setId(null);
        applyNormalizedDefaults(payload);
        payload.setCreatedBy(currentUser.getId());
        payload.setCreatedAt(LocalDateTime.now(PromoCampaignService.DEFAULT_ZONE));
        payload.setUpdatedAt(LocalDateTime.now(PromoCampaignService.DEFAULT_ZONE));

        PromoCampaign saved = promoCampaignService.save(payload);
        auditService.log("CREATE_CAMPAIGN", "PromoCampaign", String.valueOf(saved.getId()), saved.getTitle());
        return ResponseEntity.ok(new ApiResponse<>(true, saved, "Campaign created"));
    }

    @PutMapping("/api/admin/campaigns/{id}")
    public ResponseEntity<ApiResponse<PromoCampaign>> updateCampaign(
            @PathVariable Long id,
            @RequestBody PromoCampaign payload
    ) {
        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Admin privileges required"));
        }
        PromoCampaign existing = promoCampaignService.findById(id).orElse(null);
        if (existing == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Campaign not found"));
        }
        if (payload.getTitle() == null || payload.getTitle().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse<>(false, null, "Campaign title is required"));
        }
        String validationError = validateCampaignDates(payload);
        if (validationError != null) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, validationError));
        }

        existing.setTitle(payload.getTitle().trim());
        existing.setSubtitle(payload.getSubtitle());
        existing.setBadgeText(payload.getBadgeText());
        existing.setCtaLabel(payload.getCtaLabel());
        existing.setTargetRoute(payload.getTargetRoute());
        existing.setTargetCategory(payload.getTargetCategory());
        existing.setImageUrl(payload.getImageUrl());
        existing.setThemeKey(payload.getThemeKey());
        existing.setPrimaryHex(payload.getPrimaryHex());
        existing.setAccentHex(payload.getAccentHex());
        existing.setPlacement(payload.getPlacement());
        existing.setRecurrenceType(payload.getRecurrenceType());
        existing.setStartMonthDay(payload.getStartMonthDay());
        existing.setEndMonthDay(payload.getEndMonthDay());
        existing.setStartAt(payload.getStartAt());
        existing.setEndAt(payload.getEndAt());
        existing.setPriority(payload.getPriority());
        existing.setActive(payload.isActive());
        applyNormalizedDefaults(existing);
        existing.setUpdatedAt(LocalDateTime.now(PromoCampaignService.DEFAULT_ZONE));

        PromoCampaign saved = promoCampaignService.save(existing);
        auditService.log("UPDATE_CAMPAIGN", "PromoCampaign", String.valueOf(saved.getId()), saved.getTitle());
        return ResponseEntity.ok(new ApiResponse<>(true, saved, "Campaign updated"));
    }

    @PutMapping("/api/admin/campaigns/{id}/toggle")
    public ResponseEntity<ApiResponse<PromoCampaign>> toggleCampaign(@PathVariable Long id) {
        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Admin privileges required"));
        }
        PromoCampaign existing = promoCampaignService.findById(id).orElse(null);
        if (existing == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Campaign not found"));
        }
        existing.setActive(!existing.isActive());
        existing.setUpdatedAt(LocalDateTime.now(PromoCampaignService.DEFAULT_ZONE));
        PromoCampaign saved = promoCampaignService.save(existing);
        auditService.log("TOGGLE_CAMPAIGN", "PromoCampaign", String.valueOf(saved.getId()),
                saved.isActive() ? "ACTIVATED" : "PAUSED");
        return ResponseEntity.ok(new ApiResponse<>(true, saved, saved.isActive() ? "Campaign activated" : "Campaign paused"));
    }

    @DeleteMapping("/api/admin/campaigns/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCampaign(@PathVariable Long id) {
        User currentUser = currentUserService.getCurrentUser();
        if (!currentUserService.isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, null, "Admin privileges required"));
        }
        PromoCampaign existing = promoCampaignService.findById(id).orElse(null);
        if (existing == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(false, null, "Campaign not found"));
        }
        promoCampaignService.deleteById(id);
        auditService.log("DELETE_CAMPAIGN", "PromoCampaign", String.valueOf(id), existing.getTitle());
        return ResponseEntity.ok(new ApiResponse<>(true, null, "Campaign deleted"));
    }

    private String validateCampaignDates(PromoCampaign payload) {
        if ("ANNUAL_FIXED_DATE".equalsIgnoreCase(payload.getRecurrenceType())) {
            if (PromoCampaignService.parseMonthDay(payload.getStartMonthDay()) == null
                    || PromoCampaignService.parseMonthDay(payload.getEndMonthDay()) == null) {
                return "Annual seasonal campaigns require valid MM-dd startMonthDay and endMonthDay values.";
            }
        }
        if (payload.getStartAt() != null && payload.getEndAt() != null
                && payload.getEndAt().isBefore(payload.getStartAt())) {
            return "endAt cannot be before startAt.";
        }
        return null;
    }

    private void applyNormalizedDefaults(PromoCampaign c) {
        c.setTitle(c.getTitle().trim());
        c.setThemeKey((c.getThemeKey() == null || c.getThemeKey().isBlank())
                ? "CUSTOM" : c.getThemeKey().trim().toUpperCase(Locale.ROOT));
        c.setPlacement((c.getPlacement() == null || c.getPlacement().isBlank())
                ? "ALL" : c.getPlacement().trim().toUpperCase(Locale.ROOT));
        c.setRecurrenceType((c.getRecurrenceType() == null || c.getRecurrenceType().isBlank())
                ? "NONE" : c.getRecurrenceType().trim().toUpperCase(Locale.ROOT));
    }
}
