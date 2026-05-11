package com.gym.dto.response;

import com.gym.enums.WorkoutType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class TrainerResponse {
    private Long id;
    private String name;
    private String email;
    private String phone;
    private String bio;
    private String specialization;
    private List<WorkoutType> workoutTypes;
    private Integer yearsExperience;
    private Double hourlyRate;
    private Double averageRating;
    private Integer reviewCount;
    private boolean available;
    private Long managerId;
    private String managerName;
    private LocalDateTime createdAt;
}
