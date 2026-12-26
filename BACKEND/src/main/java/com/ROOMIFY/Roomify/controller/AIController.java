package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.dto.ai.AIRoomRequest;
import com.ROOMIFY.Roomify.dto.ai.AIRoomResponse;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.service.AIService;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import com.ROOMIFY.Roomify.service.MediaStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

@RestController
@RequestMapping("/api/ai")
public class AIController {

    @Autowired
    private AIService aiService;

    @Autowired
    private MediaStorageService mediaStorageService;

    @Autowired
    private CurrentUserService currentUserService;

    @PostMapping("/visualize")
    public ResponseEntity<ApiResponse<AIRoomResponse>> visualizeRoom(@RequestBody AIRoomRequest request) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required to use AI room visualizer."));
        }
        try {
            byte[] imageBytes = null;
            String sourceUrl = request.getSourceImageUrl();

            if (sourceUrl != null && !sourceUrl.isBlank()) {
                int uploadsIdx = sourceUrl.indexOf("/uploads/");
                String normalizedPath = uploadsIdx >= 0 ? sourceUrl.substring(uploadsIdx) : sourceUrl;
                Optional<MediaStorageService.StoredMedia> asset = mediaStorageService.findMedia(normalizedPath);
                if (asset.isPresent()) {
                    imageBytes = asset.get().bytes();
                }
            }

            AIRoomResponse response = aiService.generateRoomArrangement(request, imageBytes);
            return ResponseEntity.ok(new ApiResponse<>(true, response, "Room visualization generated successfully"));
        } catch (Exception e) {
            String msg = (e.getMessage() != null && !e.getMessage().isBlank())
                    ? e.getMessage()
                    : "AI Generation failed. Please try again.";
            return ResponseEntity.status(500).body(new ApiResponse<>(false, null, msg));
        }
    }

    @PostMapping("/visualize-custom")
    public ResponseEntity<ApiResponse<AIRoomResponse>> visualizeCustomRoom(
            @RequestPart("request") AIRoomRequest request,
            @RequestPart("image") MultipartFile file) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required to use AI room visualizer."));
        }
        try {
            byte[] imageBytes = file.getBytes();
            AIRoomResponse response = aiService.generateRoomArrangement(request, imageBytes);
            return ResponseEntity.ok(new ApiResponse<>(true, response, "Custom room visualization generated successfully"));
        } catch (Exception e) {
            String msg = (e.getMessage() != null && !e.getMessage().isBlank())
                    ? e.getMessage()
                    : "AI Generation failed. Please try again.";
            return ResponseEntity.status(500).body(new ApiResponse<>(false, null, msg));
        }
    }
}
