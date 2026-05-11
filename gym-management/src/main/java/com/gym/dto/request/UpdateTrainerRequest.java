package com.gym.dto.request;

import com.gym.enums.WorkoutType;
import lombok.Data;

import java.util.List;

@Data
public class UpdateTrainerRequest {
    private String name;
    private String phone;
    private String bio;
    private String specialization;
    private List<WorkoutType> workoutTypes;
    private Integer yearsExperience;
    private Double hourlyRate;
    private Boolean available;
}
