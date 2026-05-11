package com.gym.controller;

import com.gym.dto.request.ReviewRequest;
import com.gym.dto.response.ApiResponse;
import com.gym.dto.response.ReviewResponse;
import com.gym.entity.User;
import com.gym.service.impl.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /**
     * POST /api/reviews
     * USER leaves a review for a trainer (1 review per trainer per user)
     */
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<ReviewResponse>> addReview(
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal User currentUser) {
        ReviewResponse review = reviewService.addReview(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(review, "Review submitted successfully"));
    }

    /**
     * PUT /api/reviews/{reviewId}
     * USER updates their own review
     */
    @PutMapping("/{reviewId}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<ReviewResponse>> updateReview(
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal User currentUser) {
        ReviewResponse review = reviewService.updateReview(reviewId, request, currentUser);
        return ResponseEntity.ok(ApiResponse.success(review, "Review updated successfully"));
    }

    /**
     * DELETE /api/reviews/{reviewId}
     * USER deletes their own review; ADMIN can delete any
     */
    @DeleteMapping("/{reviewId}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteReview(
            @PathVariable Long reviewId,
            @AuthenticationPrincipal User currentUser) {
        reviewService.deleteReview(reviewId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(null, "Review deleted successfully"));
    }
}
