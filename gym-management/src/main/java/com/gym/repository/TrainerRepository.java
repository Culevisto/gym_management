package com.gym.repository;

import com.gym.entity.Trainer;
import com.gym.enums.WorkoutType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TrainerRepository extends JpaRepository<Trainer, Long> {

    boolean existsByEmail(String email);

    List<Trainer> findByManagerId(Long managerId);

    List<Trainer> findByAvailableTrue();

    // Search trainers by name, specialization, or bio
    @Query("SELECT t FROM Trainer t WHERE " +
           "LOWER(t.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(t.specialization) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(t.bio) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<Trainer> searchTrainers(@Param("query") String query);

    // Filter by workout type
    @Query("SELECT t FROM Trainer t JOIN t.workoutTypes wt WHERE wt = :workoutType")
    List<Trainer> findByWorkoutType(@Param("workoutType") WorkoutType workoutType);

    // Filter by min rating
    @Query("SELECT t FROM Trainer t WHERE t.averageRating >= :minRating ORDER BY t.averageRating DESC")
    List<Trainer> findByMinRating(@Param("minRating") Double minRating);

    // Search + filter combined
    @Query("SELECT DISTINCT t FROM Trainer t JOIN t.workoutTypes wt WHERE " +
           "(:workoutType IS NULL OR wt = :workoutType) AND " +
           "(:minRating IS NULL OR t.averageRating >= :minRating) AND " +
           "(:query IS NULL OR LOWER(t.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(t.specialization) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<Trainer> searchAndFilter(
            @Param("query") String query,
            @Param("workoutType") WorkoutType workoutType,
            @Param("minRating") Double minRating);

    // Top rated trainers
    @Query("SELECT t FROM Trainer t ORDER BY t.averageRating DESC")
    List<Trainer> findAllOrderByRating();
}
