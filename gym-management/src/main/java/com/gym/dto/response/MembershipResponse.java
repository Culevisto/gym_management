package com.gym.dto.response;

import com.gym.enums.MembershipStatus;
import com.gym.enums.WorkoutType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class MembershipResponse {
    private Long id;
    private String planName;
    private BigDecimal price;
    private WorkoutType workoutType;
    private MembershipStatus status;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer durationMonths;
    private Long userId;
    private String userName;
    private Long enrolledById;
    private String enrolledByName;
    private LocalDateTime createdAt;
}
