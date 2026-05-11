package com.gym.service;

import com.gym.dto.request.ReviewRequest;
import com.gym.dto.response.ReviewResponse;
import com.gym.entity.Trainer;
import com.gym.entity.TrainerReview;
import com.gym.entity.User;
import com.gym.enums.Role;
import com.gym.exception.AccessDeniedException;
import com.gym.exception.DuplicateResourceException;
import com.gym.exception.ResourceNotFoundException;
import com.gym.repository.TrainerRepository;
import com.gym.repository.TrainerReviewRepository;
import com.gym.service.impl.ReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReviewService Tests")
class ReviewServiceTest {

    @Mock private TrainerReviewRepository reviewRepository;
    @Mock private TrainerRepository trainerRepository;

    @InjectMocks
    private ReviewService reviewService;

    private User regularUser;
    private User anotherUser;
    private User adminUser;
    private Trainer trainer;
    private TrainerReview review;

    @BeforeEach
    void setUp() {
        regularUser = User.builder()
                .id(1L).username("user1").fullName("User One").role(Role.USER).build();

        anotherUser = User.builder()
                .id(2L).username("user2").fullName("User Two").role(Role.USER).build();

        adminUser = User.builder()
                .id(3L).username("admin").role(Role.ADMIN).build();

        trainer = Trainer.builder()
                .id(10L).name("Trainer Alpha")
                .averageRating(0.0).reviewCount(0).build();

        review = TrainerReview.builder()
                .id(100L).user(regularUser).trainer(trainer)
                .rating(4).comment("Great trainer!").build();
    }

    // ─────────────────────────────────────────────────────────────
    // addReview
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("addReview()")
    class AddReviewTests {

        @Test
        @DisplayName("✅ User can add a review for a trainer")
        void addReview_success() {
            ReviewRequest req = new ReviewRequest();
            req.setTrainerId(10L);
            req.setRating(5);
            req.setComment("Excellent!");

            when(trainerRepository.findById(10L)).thenReturn(Optional.of(trainer));
            when(reviewRepository.existsByUserIdAndTrainerId(1L, 10L)).thenReturn(false);
            when(reviewRepository.save(any())).thenReturn(review);
            when(reviewRepository.calculateAverageRating(10L)).thenReturn(5.0);
            when(reviewRepository.countByTrainerId(10L)).thenReturn(1);
            when(trainerRepository.save(any())).thenReturn(trainer);

            ReviewResponse result = reviewService.addReview(req, regularUser);

            assertThat(result).isNotNull();
            verify(reviewRepository).save(any(TrainerReview.class));
            verify(trainerRepository).save(trainer); // rating updated
        }

        @Test
        @DisplayName("❌ Throws DuplicateResourceException when user already reviewed trainer")
        void addReview_duplicate_throwsException() {
            ReviewRequest req = new ReviewRequest();
            req.setTrainerId(10L);
            req.setRating(3);

            when(trainerRepository.findById(10L)).thenReturn(Optional.of(trainer));
            when(reviewRepository.existsByUserIdAndTrainerId(1L, 10L)).thenReturn(true);

            assertThatThrownBy(() -> reviewService.addReview(req, regularUser))
                    .isInstanceOf(DuplicateResourceException.class)
                    .hasMessageContaining("already reviewed");

            verify(reviewRepository, never()).save(any());
        }

        @Test
        @DisplayName("❌ Throws ResourceNotFoundException for non-existent trainer")
        void addReview_trainerNotFound_throwsException() {
            ReviewRequest req = new ReviewRequest();
            req.setTrainerId(999L);
            req.setRating(3);

            when(trainerRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> reviewService.addReview(req, regularUser))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ─────────────────────────────────────────────────────────────
    // updateReview
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("updateReview()")
    class UpdateReviewTests {

        @Test
        @DisplayName("✅ User updates their own review")
        void updateReview_ownReview_success() {
            ReviewRequest req = new ReviewRequest();
            req.setTrainerId(10L);
            req.setRating(3);
            req.setComment("Updated comment");

            when(reviewRepository.findById(100L)).thenReturn(Optional.of(review));
            when(reviewRepository.save(any())).thenReturn(review);
            when(reviewRepository.calculateAverageRating(10L)).thenReturn(3.0);
            when(reviewRepository.countByTrainerId(10L)).thenReturn(1);
            when(trainerRepository.save(any())).thenReturn(trainer);

            ReviewResponse result = reviewService.updateReview(100L, req, regularUser);

            assertThat(review.getRating()).isEqualTo(3);
            assertThat(review.getComment()).isEqualTo("Updated comment");
        }

        @Test
        @DisplayName("❌ User cannot update another user's review")
        void updateReview_notOwner_throwsAccessDenied() {
            ReviewRequest req = new ReviewRequest();
            req.setRating(1);
            req.setTrainerId(10L);

            when(reviewRepository.findById(100L)).thenReturn(Optional.of(review));
            // review.user = regularUser (id=1), anotherUser.id=2

            assertThatThrownBy(() -> reviewService.updateReview(100L, req, anotherUser))
                    .isInstanceOf(AccessDeniedException.class)
                    .hasMessageContaining("own reviews");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // deleteReview
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("deleteReview()")
    class DeleteReviewTests {

        @Test
        @DisplayName("✅ User deletes their own review")
        void deleteReview_ownReview_success() {
            when(reviewRepository.findById(100L)).thenReturn(Optional.of(review));
            when(reviewRepository.calculateAverageRating(10L)).thenReturn(null);
            when(reviewRepository.countByTrainerId(10L)).thenReturn(0);
            when(trainerRepository.save(any())).thenReturn(trainer);

            assertThatNoException().isThrownBy(
                    () -> reviewService.deleteReview(100L, regularUser));

            verify(reviewRepository).delete(review);
        }

        @Test
        @DisplayName("❌ User cannot delete another user's review")
        void deleteReview_notOwner_throwsAccessDenied() {
            when(reviewRepository.findById(100L)).thenReturn(Optional.of(review));

            assertThatThrownBy(() -> reviewService.deleteReview(100L, anotherUser))
                    .isInstanceOf(AccessDeniedException.class);

            verify(reviewRepository, never()).delete(any());
        }

        @Test
        @DisplayName("✅ Admin can delete any review")
        void deleteReview_adminDeletesAny_success() {
            when(reviewRepository.findById(100L)).thenReturn(Optional.of(review));
            when(reviewRepository.calculateAverageRating(10L)).thenReturn(null);
            when(reviewRepository.countByTrainerId(10L)).thenReturn(0);
            when(trainerRepository.save(any())).thenReturn(trainer);

            assertThatNoException().isThrownBy(
                    () -> reviewService.deleteReview(100L, adminUser));

            verify(reviewRepository).delete(review);
        }
    }

    // ─────────────────────────────────────────────────────────────
    // getTrainerReviews
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("getTrainerReviews()")
    class GetTrainerReviewsTests {

        @Test
        @DisplayName("✅ Returns list of reviews for a trainer")
        void getTrainerReviews_success() {
            when(trainerRepository.existsById(10L)).thenReturn(true);
            when(reviewRepository.findByTrainerId(10L)).thenReturn(List.of(review));

            List<ReviewResponse> result = reviewService.getTrainerReviews(10L);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getRating()).isEqualTo(4);
        }

        @Test
        @DisplayName("✅ Returns empty list when trainer has no reviews")
        void getTrainerReviews_empty() {
            when(trainerRepository.existsById(10L)).thenReturn(true);
            when(reviewRepository.findByTrainerId(10L)).thenReturn(List.of());

            List<ReviewResponse> result = reviewService.getTrainerReviews(10L);

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("❌ Throws ResourceNotFoundException for non-existent trainer")
        void getTrainerReviews_trainerNotFound_throwsException() {
            when(trainerRepository.existsById(999L)).thenReturn(false);

            assertThatThrownBy(() -> reviewService.getTrainerReviews(999L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
