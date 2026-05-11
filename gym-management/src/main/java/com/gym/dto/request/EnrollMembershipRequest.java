package com.gym.dto.request;

import com.gym.enums.WorkoutType;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class EnrollMembershipRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    @NotBlank(message = "Plan name is required")
    private String planName;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", message = "Price cannot be negative")
    private BigDecimal price;

    @NotNull(message = "Workout type is required")
    private WorkoutType workoutType;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    @NotNull(message = "Duration in months is required")
    @Min(value = 1, message = "Duration must be at least 1 month")
    @Max(value = 24, message = "Duration cannot exceed 24 months")
    private Integer durationMonths;
}
