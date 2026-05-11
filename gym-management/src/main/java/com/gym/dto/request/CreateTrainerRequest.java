package com.gym.dto.request;

import com.gym.enums.WorkoutType;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

@Data
public class CreateTrainerRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    private String phone;

    private String bio;

    private String specialization;

    @NotEmpty(message = "At least one workout type is required")
    private List<WorkoutType> workoutTypes;

    @Min(value = 0, message = "Years of experience cannot be negative")
    private Integer yearsExperience;

    @DecimalMin(value = "0.0", message = "Hourly rate cannot be negative")
    private Double hourlyRate;
}
