package com.gym.controller;

import com.gym.dto.request.UpdateWorkoutTypeRequest;
import com.gym.dto.response.ApiResponse;
import com.gym.dto.response.MembershipResponse;
import com.gym.dto.response.UserResponse;
import com.gym.entity.User;
import com.gym.service.MembershipService;
import com.gym.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * USER self-service endpoints
 * Accessible to USER, MANAGER, ADMIN
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final MembershipService membershipService;

    /**
     * GET /api/users/me
     * Get own profile
     */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UserResponse>> getMyProfile(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(userService.getProfile(currentUser)));
    }

    /**
     * PATCH /api/users/me/workout-type
     * User chooses their workout type: GYM | HOME_EXERCISES | OUTSIDE
     */
    @PatchMapping("/me/workout-type")
    @PreAuthorize("hasAnyRole('USER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateWorkoutType(
            @Valid @RequestBody UpdateWorkoutTypeRequest request,
            @AuthenticationPrincipal User currentUser) {
        UserResponse updated = userService.updateWorkoutType(currentUser.getId(), request, currentUser);
        return ResponseEntity.ok(ApiResponse.success(updated, "Workout type updated successfully"));
    }

    /**
     * PATCH /api/users/me/trainer/{trainerId}
     * User selects / changes their trainer
     */
    @PatchMapping("/me/trainer/{trainerId}")
    @PreAuthorize("hasAnyRole('USER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> chooseTrainer(
            @PathVariable Long trainerId,
            @AuthenticationPrincipal User currentUser) {
        UserResponse updated = userService.assignTrainer(currentUser.getId(), trainerId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(updated, "Trainer assigned successfully"));
    }

    /**
     * GET /api/users/me/memberships
     * User views their own memberships
     */
    @GetMapping("/me/memberships")
    @PreAuthorize("hasAnyRole('USER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<MembershipResponse>>> getMyMemberships(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.success(membershipService.getMyMemberships(currentUser)));
    }

    /**
     * DELETE /api/users/me/memberships/{membershipId}
     * User cancels their own membership
     */
    @DeleteMapping("/me/memberships/{membershipId}")
    @PreAuthorize("hasAnyRole('USER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<ApiResponse<MembershipResponse>> cancelMyMembership(
            @PathVariable Long membershipId,
            @AuthenticationPrincipal User currentUser) {
        MembershipResponse cancelled = membershipService.cancelMembership(membershipId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(cancelled, "Membership cancelled"));
    }
}
