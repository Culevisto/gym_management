package com.gym.service.impl;

import com.gym.dto.request.ReviewRequest;
import com.gym.dto.response.ReviewResponse;
import com.gym.entity.Trainer;
import com.gym.entity.TrainerReview;
import com.gym.entity.User;
import com.gym.exception.AccessDeniedException;
import com.gym.exception.DuplicateResourceException;
import com.gym.exception.ResourceNotFoundException;
import com.gym.repository.TrainerRepository;
import com.gym.repository.TrainerReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewService {

    private final TrainerReviewRepository reviewRepository;
    private final TrainerRepository trainerRepository;

    public ReviewResponse addReview(ReviewRequest request, User user) {
        Trainer trainer = trainerRepository.findById(request.getTrainerId())
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found: " + request.getTrainerId()));

        // Check if user already reviewed this trainer
        if (reviewRepository.existsByUserIdAndTrainerId(user.getId(), trainer.getId())) {
            throw new DuplicateResourceException("You have already reviewed this trainer");
        }

        // Validate rating
        if (request.getRating() < 1 || request.getRating() > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }

        TrainerReview review = TrainerReview.builder()
                .user(user)
                .trainer(trainer)
                .rating(request.getRating())
                .comment(request.getComment())
                .build();

        reviewRepository.save(review);

        // Update trainer's average rating
        updateTrainerRating(trainer);

        return toResponse(review);
    }

    public ReviewResponse updateReview(Long reviewId, ReviewRequest request, User user) {
        TrainerReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found: " + reviewId));

        if (!review.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You can only update your own reviews");
        }

        review.setRating(request.getRating());
        review.setComment(request.getComment());
        reviewRepository.save(review);

        updateTrainerRating(review.getTrainer());

        return toResponse(review);
    }

    public void deleteReview(Long reviewId, User user) {
        TrainerReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found: " + reviewId));

        // Users delete own reviews; admin can delete any
        if (user.getRole().name().equals("USER") && !review.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You can only delete your own reviews");
        }

        Trainer trainer = review.getTrainer();
        reviewRepository.delete(review);
        updateTrainerRating(trainer);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getTrainerReviews(Long trainerId) {
        if (!trainerRepository.existsById(trainerId)) {
            throw new ResourceNotFoundException("Trainer not found: " + trainerId);
        }
        return reviewRepository.findByTrainerId(trainerId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private void updateTrainerRating(Trainer trainer) {
        Double avg = reviewRepository.calculateAverageRating(trainer.getId());
        Integer count = reviewRepository.countByTrainerId(trainer.getId());
        trainer.setAverageRating(avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0);
        trainer.setReviewCount(count != null ? count : 0);
        trainerRepository.save(trainer);
    }

    private ReviewResponse toResponse(TrainerReview review) {
        return ReviewResponse.builder()
                .id(review.getId())
                .userId(review.getUser().getId())
                .userName(review.getUser().getFullName())
                .trainerId(review.getTrainer().getId())
                .trainerName(review.getTrainer().getName())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
