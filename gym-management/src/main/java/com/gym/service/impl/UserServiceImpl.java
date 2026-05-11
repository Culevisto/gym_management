package com.gym.service.impl;

import com.gym.dto.request.CreateManagerRequest;
import com.gym.dto.request.RegisterUserRequest;
import com.gym.dto.request.UpdateWorkoutTypeRequest;
import com.gym.dto.response.UserResponse;
import com.gym.entity.Trainer;
import com.gym.entity.User;
import com.gym.enums.Role;
import com.gym.exception.AccessDeniedException;
import com.gym.exception.DuplicateResourceException;
import com.gym.exception.ResourceNotFoundException;
import com.gym.repository.TrainerRepository;
import com.gym.repository.UserRepository;
import com.gym.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final TrainerRepository trainerRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserResponse createManager(CreateManagerRequest request) {
        validateUsernameAndEmail(request.getUsername(), request.getEmail());

        User manager = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .fullName(request.getFullName())
                .phone(request.getPhone())
                .role(Role.MANAGER)
                .enabled(true)
                .build();

        return toResponse(userRepository.save(manager));
    }

    @Override
    public UserResponse registerUser(RegisterUserRequest request, User manager) {
        validateUsernameAndEmail(request.getUsername(), request.getEmail());

        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .fullName(request.getFullName())
                .phone(request.getPhone())
                .role(Role.USER)
                .workoutType(request.getWorkoutType())
                .createdBy(manager)
                .enabled(true)
                .build();

        return toResponse(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile(User currentUser) {
        return toResponse(currentUser);
    }

    @Override
    public UserResponse updateWorkoutType(Long userId, UpdateWorkoutTypeRequest request, User currentUser) {
        User user = getUserEntityById(userId);

        // Users can only update their own workout type; admin/manager can update any
        if (currentUser.getRole() == Role.USER && !currentUser.getId().equals(userId)) {
            throw new AccessDeniedException("You can only update your own workout type");
        }

        user.setWorkoutType(request.getWorkoutType());
        return toResponse(userRepository.save(user));
    }

    @Override
    public UserResponse assignTrainer(Long userId, Long trainerId, User currentUser) {
        User user = getUserEntityById(userId);

        // Users can only assign trainer to themselves; manager/admin can assign to any user under them
        if (currentUser.getRole() == Role.USER && !currentUser.getId().equals(userId)) {
            throw new AccessDeniedException("You can only assign a trainer for yourself");
        }

        if (currentUser.getRole() == Role.MANAGER) {
            // Manager can only assign trainers to their own students
            boolean isMyStudent = user.getCreatedBy() != null &&
                                  user.getCreatedBy().getId().equals(currentUser.getId());
            if (!isMyStudent) {
                throw new AccessDeniedException("You can only manage your own students");
            }
        }

        Trainer trainer = trainerRepository.findById(trainerId)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found with id: " + trainerId));

        if (!trainer.isAvailable()) {
            throw new IllegalArgumentException("This trainer is currently unavailable");
        }

        user.setTrainer(trainer);
        return toResponse(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getMyStudents(User manager) {
        return userRepository.findStudentsByManagerId(manager.getId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findByRole(Role.USER)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllManagers() {
        return userRepository.findByRole(Role.MANAGER)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> searchUsers(String query) {
        return userRepository.searchUsers(query)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteUser(Long userId) {
        User user = getUserEntityById(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new AccessDeniedException("Cannot delete admin user");
        }
        userRepository.delete(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long userId) {
        return toResponse(getUserEntityById(userId));
    }

    @Override
    public UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .role(user.getRole())
                .workoutType(user.getWorkoutType())
                .trainerId(user.getTrainer() != null ? user.getTrainer().getId() : null)
                .trainerName(user.getTrainer() != null ? user.getTrainer().getName() : null)
                .createdById(user.getCreatedBy() != null ? user.getCreatedBy().getId() : null)
                .createdByName(user.getCreatedBy() != null ? user.getCreatedBy().getFullName() : null)
                .createdAt(user.getCreatedAt())
                .build();
    }

    private User getUserEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private void validateUsernameAndEmail(String username, String email) {
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username already taken: " + username);
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email already registered: " + email);
        }
    }
}
