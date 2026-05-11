package com.gym.dto.response;

import com.gym.enums.Role;
import com.gym.enums.WorkoutType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class UserResponse {
    private Long id;
    private String username;
    private String email;
    private String fullName;
    private String phone;
    private Role role;
    private WorkoutType workoutType;
    private Long trainerId;
    private String trainerName;
    private Long createdById;
    private String createdByName;
    private LocalDateTime createdAt;
}
