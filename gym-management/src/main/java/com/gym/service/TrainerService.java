package com.gym.service;

import com.gym.dto.request.CreateTrainerRequest;
import com.gym.dto.request.UpdateTrainerRequest;
import com.gym.dto.response.TrainerResponse;
import com.gym.entity.User;
import com.gym.enums.WorkoutType;

import java.util.List;

public interface TrainerService {

    TrainerResponse createTrainer(CreateTrainerRequest request, User manager);

    TrainerResponse updateTrainer(Long trainerId, UpdateTrainerRequest request, User currentUser);

    void deleteTrainer(Long trainerId, User currentUser);

    TrainerResponse getTrainerById(Long trainerId);

    List<TrainerResponse> getAllTrainers();

    List<TrainerResponse> getMyTrainers(User manager);

    List<TrainerResponse> searchAndFilter(String query, WorkoutType workoutType, Double minRating);

    List<TrainerResponse> getTopRated();

    // Assign trainer to a user (manager action)
    void assignTrainerToUser(Long trainerId, Long userId, User manager);
}
