package com.gym.controller;

import com.gym.dto.request.CreateTrainerRequest;
import com.gym.dto.request.UpdateTrainerRequest;
import com.gym.dto.response.ApiResponse;
import com.gym.dto.response.ReviewResponse;
import com.gym.dto.response.TrainerResponse;
import com.gym.entity.User;
import com.gym.enums.WorkoutType;
import com.gym.service.TrainerService;
import com.gym.service.impl.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trainers")
@RequiredArgsConstructor
public class TrainerController {

    private final TrainerService trainerService;
    private final ReviewService reviewService;

    /**
     * POST /api/trainers
     * MANAGER/ADMIN creates a trainer
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<TrainerResponse>> createTrainer(
            @Valid @RequestBody CreateTrainerRequest request,
            @AuthenticationPrincipal User currentUser) {
        TrainerResponse trainer = trainerService.createTrainer(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(trainer, "Trainer created successfully"));
    }

    /**
     * GET /api/trainers
     * All authenticated users — view all trainers
     */
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<TrainerResponse>>> getAllTrainers() {
        return ResponseEntity.ok(ApiResponse.success(trainerService.getAllTrainers()));
    }

    /**
     * GET /api/trainers/top-rated
     * Trainers sorted by rating (authenticated)
     */
    @GetMapping("/top-rated")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<TrainerResponse>>> getTopRated() {
        return ResponseEntity.ok(ApiResponse.success(trainerService.getTopRated()));
    }

    /**
     * GET /api/trainers/search?q=...&workoutType=GYM&minRating=4.0
     * Public search & filter — no auth needed
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<TrainerResponse>>> searchTrainers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) WorkoutType workoutType,
            @RequestParam(required = false) Double minRating) {
        return ResponseEntity.ok(ApiResponse.success(
                trainerService.searchAndFilter(q, workoutType, minRating)));
    }

    /**
     * GET /api/trainers/{id}
     * Get trainer details (authenticated)
     */
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<TrainerResponse>> getTrainerById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(trainerService.getTrainerById(id)));
    }

    /**
     * PUT /api/trainers/{id}
     * MANAGER/ADMIN update trainer info
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<TrainerResponse>> updateTrainer(
            @PathVariable Long id,
            @RequestBody UpdateTrainerRequest request,
            @AuthenticationPrincipal User currentUser) {
        TrainerResponse updated = trainerService.updateTrainer(id, request, currentUser);
        return ResponseEntity.ok(ApiResponse.success(updated, "Trainer updated successfully"));
    }

    /**
     * DELETE /api/trainers/{id}
     * MANAGER/ADMIN delete trainer
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<Void>> deleteTrainer(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser) {
        trainerService.deleteTrainer(id, currentUser);
        return ResponseEntity.ok(ApiResponse.success(null, "Trainer deleted successfully"));
    }

    /**
     * GET /api/trainers/{id}/reviews
     * Public — anyone can see trainer reviews
     */
    @GetMapping("/{id}/reviews")
    public ResponseEntity<ApiResponse<List<ReviewResponse>>> getTrainerReviews(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getTrainerReviews(id)));
    }
}
