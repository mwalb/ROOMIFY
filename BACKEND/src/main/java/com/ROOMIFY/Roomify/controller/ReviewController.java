package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.ApiResponse;
import com.ROOMIFY.Roomify.dto.ReviewResponseDTO;
import com.ROOMIFY.Roomify.model.Review;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.repository.ReviewRepository;
import com.ROOMIFY.Roomify.repository.UserRepository;
import com.ROOMIFY.Roomify.service.CurrentUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CurrentUserService currentUserService;

    private List<ReviewResponseDTO> toDTOList(List<Review> reviews) {
        if (reviews.isEmpty()) return Collections.emptyList();

        Set<Long> userIds = reviews.stream()
                .map(Review::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap() :
                userRepository.findAllById(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        return reviews.stream()
                .map(r -> ReviewResponseDTO.fromEntity(r, userMap.get(r.getUserId())))
                .collect(Collectors.toList());
    }

    @GetMapping("/room/{roomId}")
    public ResponseEntity<ApiResponse<List<ReviewResponseDTO>>> getRoomReviews(@PathVariable Long roomId) {
        List<Review> reviews = reviewRepository.findByRoomIdOrderByCreatedAtDesc(roomId);
        return ResponseEntity.ok(new ApiResponse<>(true, toDTOList(reviews), "Reviews retrieved"));
    }

    @GetMapping("/room/{roomId}/summary")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getRoomReviewSummary(@PathVariable Long roomId) {
        List<Review> reviews = reviewRepository.findByRoomIdOrderByCreatedAtDesc(roomId);
        double avg = reviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
        Map<String, Object> summary = new HashMap<>();
        summary.put("averageRating", Math.round(avg * 10.0) / 10.0);
        summary.put("totalReviews", reviews.size());

        return ResponseEntity.ok(new ApiResponse<>(true, summary, "Summary retrieved"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReviewResponseDTO>> addReview(@RequestBody Review review) {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(false, null, "Authentication required to submit a review"));
        }
        if (review == null || review.getRoomId() == null) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse<>(false, null, "roomId is required"));
        }
        if (review.getRating() < 1 || review.getRating() > 5) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, null, "Rating must be between 1 and 5 stars"));
        }

        // Always bind the review author to the authenticated user (prevents impersonation)
        review.setId(null);
        review.setUserId(currentUser.getId());
        review.setUserName(currentUser.getName());
        review.setCreatedAt(LocalDateTime.now());

        Review saved = reviewRepository.save(review);
        return ResponseEntity.ok(new ApiResponse<>(true, ReviewResponseDTO.fromEntity(saved, currentUser), "Review submitted successfully"));
    }
}
