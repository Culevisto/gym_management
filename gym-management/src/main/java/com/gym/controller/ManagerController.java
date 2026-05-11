package com.gym.controller;

import com.gym.dto.request.EnrollMembershipRequest;
import com.gym.dto.request.RegisterUserRequest;
import com.gym.dto.response.ApiResponse;
import com.gym.dto.response.MembershipResponse;
import com.gym.dto.response.UserResponse;
import com.gym.entity.User;
import com.gym.service.MembershipService;
import com.gym.service.UserService;
import com.gym.service.impl.TrainerServiceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * MANAGER endpoints (also accessible by ADMIN)
 */
@RestController
@RequestMapping("/api/manager")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
@RequiredArgsConstructor
public class ManagerController {

    private final UserService userService;
    private final MembershipService membershipService;
    private final TrainerServiceImpl trainerService;

    /**
     * POST /api/manager/users
     * Manager registers a new user (student) under their management
     */
    @PostMapping("/users")
    public ResponseEntity<ApiResponse<UserResponse>> registerUser(
            @Valid @RequestBody RegisterUserRequest request,
            @AuthenticationPrincipal User manager) {
        UserResponse user = userService.registerUser(request, manager);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(user, "User registered successfully"));
    }

    /**
     * GET /api/manager/users
     * Get all students under this manager
     */
    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getMyStudents(
            @AuthenticationPrincipal User manager) {
        return ResponseEntity.ok(ApiResponse.success(userService.getMyStudents(manager)));
    }

    /**
     * POST /api/manager/trainers/{trainerId}/assign/{userId}
     * Manager assigns one of their trainers to one of their students
     */
    @PostMapping("/trainers/{trainerId}/assign/{userId}")
    public ResponseEntity<ApiResponse<Void>> assignTrainerToUser(
            @PathVariable Long trainerId,
            @PathVariable Long userId,
            @AuthenticationPrincipal User manager) {
        trainerService.assignTrainerToUser(trainerId, userId, manager);
        return ResponseEntity.ok(ApiResponse.success(null, "Trainer assigned successfully"));
    }

    /**
     * POST /api/manager/memberships
     * Manager enrolls a user in a membership plan
     */
    @PostMapping("/memberships")
    public ResponseEntity<ApiResponse<MembershipResponse>> enrollUser(
            @Valid @RequestBody EnrollMembershipRequest request,
            @AuthenticationPrincipal User manager) {
        MembershipResponse membership = membershipService.enrollUser(request, manager);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(membership, "User enrolled in plan successfully"));
    }

    /**
     * GET /api/manager/memberships
     * Get memberships enrolled by this manager
     */
    @GetMapping("/memberships")
    public ResponseEntity<ApiResponse<List<MembershipResponse>>> getEnrolledMemberships(
            @AuthenticationPrincipal User manager) {
        // Get all memberships for their students
        List<UserResponse> students = userService.getMyStudents(manager);
        List<MembershipResponse> all = students.stream()
                .flatMap(s -> membershipService.getUserMemberships(s.getId(), manager).stream())
                .toList();
        return ResponseEntity.ok(ApiResponse.success(all));
    }

    /**
     * GET /api/manager/trainers
     * Manager sees their own trainers
     */
    @GetMapping("/trainers")
    public ResponseEntity<ApiResponse<?>> getMyTrainers(@AuthenticationPrincipal User manager) {
        return ResponseEntity.ok(ApiResponse.success(trainerService.getMyTrainers(manager)));
    }

    /**
     * DELETE /api/manager/memberships/{membershipId}
     * Cancel a membership
     */
    @DeleteMapping("/memberships/{membershipId}")
    public ResponseEntity<ApiResponse<MembershipResponse>> cancelMembership(
            @PathVariable Long membershipId,
            @AuthenticationPrincipal User manager) {
        MembershipResponse membership = membershipService.cancelMembership(membershipId, manager);
        return ResponseEntity.ok(ApiResponse.success(membership, "Membership cancelled"));
    }
}
