package com.gym.service;

import com.gym.dto.request.CreateManagerRequest;
import com.gym.dto.request.RegisterUserRequest;
import com.gym.dto.request.UpdateWorkoutTypeRequest;
import com.gym.dto.response.UserResponse;
import com.gym.entity.User;

import java.util.List;

public interface UserService {

    // ADMIN: create manager
    UserResponse createManager(CreateManagerRequest request);

    // MANAGER: register a user under their management
    UserResponse registerUser(RegisterUserRequest request, User manager);

    // Get current user profile
    UserResponse getProfile(User currentUser);

    // USER: update workout type preference
    UserResponse updateWorkoutType(Long userId, UpdateWorkoutTypeRequest request, User currentUser);

    // USER: assign trainer to self
    UserResponse assignTrainer(Long userId, Long trainerId, User currentUser);

    // MANAGER: get list of their students
    List<UserResponse> getMyStudents(User manager);

    // ADMIN: get all users
    List<UserResponse> getAllUsers();

    // ADMIN: get all managers
    List<UserResponse> getAllManagers();

    // Search users (MANAGER/ADMIN)
    List<UserResponse> searchUsers(String query);

    // Delete user (ADMIN)
    void deleteUser(Long userId);

    // Get user by id
    UserResponse getUserById(Long userId);

    // Helper to map entity to response
    UserResponse toResponse(User user);
}
