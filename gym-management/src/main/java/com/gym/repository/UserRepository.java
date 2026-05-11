package com.gym.repository;

import com.gym.entity.User;
import com.gym.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    List<User> findByRole(Role role);

    // Find all users created by a specific manager
    List<User> findByCreatedByIdAndRole(Long managerId, Role role);

    // Find all users assigned to a specific trainer
    List<User> findByTrainerId(Long trainerId);

    // Manager's students
    @Query("SELECT u FROM User u WHERE u.createdBy.id = :managerId AND u.role = 'USER'")
    List<User> findStudentsByManagerId(@Param("managerId") Long managerId);

    // Search users by name or email
    @Query("SELECT u FROM User u WHERE u.role = 'USER' AND " +
           "(LOWER(u.fullName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<User> searchUsers(@Param("query") String query);
}
