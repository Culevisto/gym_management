package com.gym.service.impl;

import com.gym.dto.request.CreateTrainerRequest;
import com.gym.dto.request.UpdateTrainerRequest;
import com.gym.dto.response.TrainerResponse;
import com.gym.entity.Trainer;
import com.gym.entity.User;
import com.gym.enums.Role;
import com.gym.enums.WorkoutType;
import com.gym.exception.AccessDeniedException;
import com.gym.exception.DuplicateResourceException;
import com.gym.exception.ResourceNotFoundException;
import com.gym.repository.TrainerRepository;
import com.gym.repository.UserRepository;
import com.gym.service.TrainerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class TrainerServiceImpl implements TrainerService {

    private final TrainerRepository trainerRepository;
    private final UserRepository userRepository;

    @Override
    public TrainerResponse createTrainer(CreateTrainerRequest request, User manager) {
        if (trainerRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Trainer with email already exists: " + request.getEmail());
        }

        Trainer trainer = Trainer.builder()
                .name(request.getName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .bio(request.getBio())
                .specialization(request.getSpecialization())
                .workoutTypes(request.getWorkoutTypes())
                .yearsExperience(request.getYearsExperience())
                .hourlyRate(request.getHourlyRate())
                .averageRating(0.0)
                .reviewCount(0)
                .available(true)
                .manager(manager)
                .build();

        return toResponse(trainerRepository.save(trainer));
    }

    @Override
    public TrainerResponse updateTrainer(Long trainerId, UpdateTrainerRequest request, User currentUser) {
        Trainer trainer = getTrainerEntityById(trainerId);

        // Manager can only update their own trainers; Admin can update all
        if (currentUser.getRole() == Role.MANAGER &&
            (trainer.getManager() == null || !trainer.getManager().getId().equals(currentUser.getId()))) {
            throw new AccessDeniedException("You can only manage trainers assigned to you");
        }

        if (request.getName() != null) trainer.setName(request.getName());
        if (request.getPhone() != null) trainer.setPhone(request.getPhone());
        if (request.getBio() != null) trainer.setBio(request.getBio());
        if (request.getSpecialization() != null) trainer.setSpecialization(request.getSpecialization());
        if (request.getWorkoutTypes() != null) trainer.setWorkoutTypes(request.getWorkoutTypes());
        if (request.getYearsExperience() != null) trainer.setYearsExperience(request.getYearsExperience());
        if (request.getHourlyRate() != null) trainer.setHourlyRate(request.getHourlyRate());
        if (request.getAvailable() != null) trainer.setAvailable(request.getAvailable());

        return toResponse(trainerRepository.save(trainer));
    }

    @Override
    public void deleteTrainer(Long trainerId, User currentUser) {
        Trainer trainer = getTrainerEntityById(trainerId);

        if (currentUser.getRole() == Role.MANAGER &&
            (trainer.getManager() == null || !trainer.getManager().getId().equals(currentUser.getId()))) {
            throw new AccessDeniedException("You can only delete your own trainers");
        }

        trainerRepository.delete(trainer);
    }

    @Override
    @Transactional(readOnly = true)
    public TrainerResponse getTrainerById(Long trainerId) {
        return toResponse(getTrainerEntityById(trainerId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainerResponse> getAllTrainers() {
        return trainerRepository.findAll()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainerResponse> getMyTrainers(User manager) {
        return trainerRepository.findByManagerId(manager.getId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainerResponse> searchAndFilter(String query, WorkoutType workoutType, Double minRating) {
        return trainerRepository.searchAndFilter(query, workoutType, minRating)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainerResponse> getTopRated() {
        return trainerRepository.findAllOrderByRating()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public void assignTrainerToUser(Long trainerId, Long userId, User manager) {
        Trainer trainer = getTrainerEntityById(trainerId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        // Manager can only assign trainers to their own students
        if (manager.getRole() == Role.MANAGER) {
            boolean isMyStudent = user.getCreatedBy() != null &&
                                  user.getCreatedBy().getId().equals(manager.getId());
            if (!isMyStudent) {
                throw new AccessDeniedException("You can only assign trainers to your own students");
            }

            boolean isMyTrainer = trainer.getManager() != null &&
                                  trainer.getManager().getId().equals(manager.getId());
            if (!isMyTrainer) {
                throw new AccessDeniedException("You can only assign your own trainers");
            }
        }

        user.setTrainer(trainer);
        userRepository.save(user);
    }

    public TrainerResponse toResponse(Trainer trainer) {
        return TrainerResponse.builder()
                .id(trainer.getId())
                .name(trainer.getName())
                .email(trainer.getEmail())
                .phone(trainer.getPhone())
                .bio(trainer.getBio())
                .specialization(trainer.getSpecialization())
                .workoutTypes(trainer.getWorkoutTypes())
                .yearsExperience(trainer.getYearsExperience())
                .hourlyRate(trainer.getHourlyRate())
                .averageRating(trainer.getAverageRating())
                .reviewCount(trainer.getReviewCount())
                .available(trainer.isAvailable())
                .managerId(trainer.getManager() != null ? trainer.getManager().getId() : null)
                .managerName(trainer.getManager() != null ? trainer.getManager().getFullName() : null)
                .createdAt(trainer.getCreatedAt())
                .build();
    }

    private Trainer getTrainerEntityById(Long id) {
        return trainerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found with id: " + id));
    }
}
