package com.gym.controller;

import com.gym.dto.request.CreateManagerRequest;
import com.gym.dto.response.ApiResponse;
import com.gym.dto.response.MembershipResponse;
import com.gym.dto.response.UserResponse;
import com.gym.service.MembershipService;
import com.gym.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ADMIN-only endpoints
 * All endpoints here require ROLE_ADMIN
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final MembershipService membershipService;

    /**
     * POST /api/admin/managers
     * Admin creates a manager with login/password
     */
    @PostMapping("/managers")
    public ResponseEntity<ApiResponse<UserResponse>> createManager(
            @Valid @RequestBody CreateManagerRequest request) {
        UserResponse manager = userService.createManager(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(manager, "Manager created successfully"));
    }

    /**
     * GET /api/admin/managers
     * List all managers
     */
    @GetMapping("/managers")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllManagers() {
        return ResponseEntity.ok(ApiResponse.success(userService.getAllManagers()));
    }

    /**
     * GET /api/admin/users
     * List all regular users
     */
    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers() {
        return ResponseEntity.ok(ApiResponse.success(userService.getAllUsers()));
    }

    /**
     * GET /api/admin/users/search?q=query
     */
    @GetMapping("/users/search")
    public ResponseEntity<ApiResponse<List<UserResponse>>> searchUsers(@RequestParam String q) {
        return ResponseEntity.ok(ApiResponse.success(userService.searchUsers(q)));
    }

    /**
     * GET /api/admin/users/{id}
     */
    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(userService.getUserById(id)));
    }

    /**
     * DELETE /api/admin/users/{id}
     */
    @DeleteMapping("/users/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.success(null, "User deleted successfully"));
    }

    /**
     * GET /api/admin/memberships
     * All memberships across the system
     */
    @GetMapping("/memberships")
    public ResponseEntity<ApiResponse<List<MembershipResponse>>> getAllMemberships() {
        return ResponseEntity.ok(ApiResponse.success(membershipService.getAllMemberships()));
    }
}
