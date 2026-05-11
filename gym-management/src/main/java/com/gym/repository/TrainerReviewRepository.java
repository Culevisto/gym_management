package com.gym.repository;

import com.gym.entity.TrainerReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TrainerReviewRepository extends JpaRepository<TrainerReview, Long> {

    List<TrainerReview> findByTrainerId(Long trainerId);

    Optional<TrainerReview> findByUserIdAndTrainerId(Long userId, Long trainerId);

    boolean existsByUserIdAndTrainerId(Long userId, Long trainerId);

    @Query("SELECT AVG(r.rating) FROM TrainerReview r WHERE r.trainer.id = :trainerId")
    Double calculateAverageRating(@Param("trainerId") Long trainerId);

    @Query("SELECT COUNT(r) FROM TrainerReview r WHERE r.trainer.id = :trainerId")
    Integer countByTrainerId(@Param("trainerId") Long trainerId);
}
