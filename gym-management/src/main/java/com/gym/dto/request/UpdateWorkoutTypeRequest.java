package com.gym.dto.request;

import com.gym.enums.WorkoutType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateWorkoutTypeRequest {

    @NotNull(message = "Workout type is required (GYM, HOME_EXERCISES, OUTSIDE)")
    private WorkoutType workoutType;
}
