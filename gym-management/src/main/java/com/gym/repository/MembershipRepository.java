package com.gym.repository;

import com.gym.entity.Membership;
import com.gym.enums.MembershipStatus;
import com.gym.enums.WorkoutType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface MembershipRepository extends JpaRepository<Membership, Long> {

    List<Membership> findByUserId(Long userId);

    List<Membership> findByUserIdAndStatus(Long userId, MembershipStatus status);

    Optional<Membership> findByUserIdAndStatusAndWorkoutType(
            Long userId, MembershipStatus status, WorkoutType workoutType);

    // Memberships enrolled by a specific manager
    List<Membership> findByEnrolledById(Long managerId);

    // Memberships expiring soon
    @Query("SELECT m FROM Membership m WHERE m.status = 'ACTIVE' AND m.endDate <= :date")
    List<Membership> findExpiringSoon(@Param("date") LocalDate date);

    // Stats: count by status
    @Query("SELECT m.status, COUNT(m) FROM Membership m GROUP BY m.status")
    List<Object[]> countByStatus();
}
