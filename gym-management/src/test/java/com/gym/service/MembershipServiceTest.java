package com.gym.service;

import com.gym.dto.request.EnrollMembershipRequest;
import com.gym.dto.response.MembershipResponse;
import com.gym.entity.Membership;
import com.gym.entity.User;
import com.gym.enums.MembershipStatus;
import com.gym.enums.Role;
import com.gym.enums.WorkoutType;
import com.gym.exception.AccessDeniedException;
import com.gym.exception.ResourceNotFoundException;
import com.gym.repository.MembershipRepository;
import com.gym.repository.UserRepository;
import com.gym.service.impl.MembershipServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MembershipService Tests")
class MembershipServiceTest {

    @Mock private MembershipRepository membershipRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private MembershipServiceImpl membershipService;

    private User managerUser;
    private User regularUser;
    private User strangerUser;
    private Membership activeMembership;

    @BeforeEach
    void setUp() {
        managerUser = User.builder()
                .id(1L).username("manager").role(Role.MANAGER).fullName("Manager").build();

        regularUser = User.builder()
                .id(2L).username("user1").role(Role.USER).fullName("User One")
                .createdBy(managerUser).build();

        strangerUser = User.builder()
                .id(3L).username("user2").role(Role.USER).fullName("User Two").build();

        activeMembership = Membership.builder()
                .id(100L).planName("Gold Plan")
                .price(new BigDecimal("49.99"))
                .workoutType(WorkoutType.GYM)
                .status(MembershipStatus.ACTIVE)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusMonths(3))
                .durationMonths(3)
                .user(regularUser)
                .enrolledBy(managerUser)
                .build();
    }

    // ─────────────────────────────────────────────────────────────
    // enrollUser
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("enrollUser()")
    class EnrollUserTests {

        @Test
        @DisplayName("✅ Manager enrolls their own student in a plan")
        void enrollUser_ownStudent_success() {
            EnrollMembershipRequest req = buildRequest(2L, "Gold Plan", WorkoutType.GYM, 3);

            when(userRepository.findById(2L)).thenReturn(Optional.of(regularUser));
            when(membershipRepository.save(any())).thenReturn(activeMembership);

            MembershipResponse result = membershipService.enrollUser(req, managerUser);

            assertThat(result.getPlanName()).isEqualTo("Gold Plan");
            assertThat(result.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
            verify(membershipRepository).save(any(Membership.class));
        }

        @Test
        @DisplayName("❌ Manager cannot enroll a student from another manager")
        void enrollUser_notOwnStudent_throwsAccessDenied() {
            EnrollMembershipRequest req = buildRequest(3L, "Silver", WorkoutType.GYM, 1);
            // strangerUser.createdBy = null (different manager)
            when(userRepository.findById(3L)).thenReturn(Optional.of(strangerUser));

            assertThatThrownBy(() -> membershipService.enrollUser(req, managerUser))
                    .isInstanceOf(AccessDeniedException.class)
                    .hasMessageContaining("own students");

            verify(membershipRepository, never()).save(any());
        }

        @Test
        @DisplayName("❌ Throws ResourceNotFoundException for non-existent user")
        void enrollUser_userNotFound_throwsException() {
            EnrollMembershipRequest req = buildRequest(999L, "Plan", WorkoutType.GYM, 1);
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> membershipService.enrollUser(req, managerUser))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("✅ End date is correctly calculated from start + duration")
        void enrollUser_endDateCalculation_correct() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);
            EnrollMembershipRequest req = buildRequest(2L, "Plan", WorkoutType.HOME_EXERCISES, 6);
            req.setStartDate(startDate);

            when(userRepository.findById(2L)).thenReturn(Optional.of(regularUser));

            Membership savedMembership = Membership.builder()
                    .id(200L).planName("Plan").price(new BigDecimal("29.99"))
                    .workoutType(WorkoutType.HOME_EXERCISES)
                    .status(MembershipStatus.ACTIVE)
                    .startDate(startDate)
                    .endDate(startDate.plusMonths(6))
                    .durationMonths(6)
                    .user(regularUser).enrolledBy(managerUser).build();

            when(membershipRepository.save(any())).thenReturn(savedMembership);

            MembershipResponse result = membershipService.enrollUser(req, managerUser);

            assertThat(result.getEndDate()).isEqualTo(LocalDate.of(2024, 7, 1));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // cancelMembership
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("cancelMembership()")
    class CancelMembershipTests {

        @Test
        @DisplayName("✅ User cancels their own active membership")
        void cancelMembership_ownMembership_success() {
            when(membershipRepository.findById(100L)).thenReturn(Optional.of(activeMembership));
            when(membershipRepository.save(any())).thenReturn(activeMembership);

            MembershipResponse result = membershipService.cancelMembership(100L, regularUser);

            assertThat(result.getStatus()).isEqualTo(MembershipStatus.CANCELLED);
        }

        @Test
        @DisplayName("❌ User cannot cancel another user's membership")
        void cancelMembership_notOwner_throwsAccessDenied() {
            when(membershipRepository.findById(100L)).thenReturn(Optional.of(activeMembership));

            assertThatThrownBy(() -> membershipService.cancelMembership(100L, strangerUser))
                    .isInstanceOf(AccessDeniedException.class)
                    .hasMessageContaining("own memberships");
        }

        @Test
        @DisplayName("❌ Throws exception when cancelling already-cancelled membership")
        void cancelMembership_alreadyCancelled_throwsException() {
            activeMembership.setStatus(MembershipStatus.CANCELLED);
            when(membershipRepository.findById(100L)).thenReturn(Optional.of(activeMembership));

            assertThatThrownBy(() -> membershipService.cancelMembership(100L, regularUser))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already cancelled");
        }

        @Test
        @DisplayName("✅ Manager can cancel membership of their student")
        void cancelMembership_managerCancels_success() {
            when(membershipRepository.findById(100L)).thenReturn(Optional.of(activeMembership));
            when(membershipRepository.save(any())).thenReturn(activeMembership);

            assertThatNoException().isThrownBy(
                    () -> membershipService.cancelMembership(100L, managerUser));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // getMyMemberships
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("getMyMemberships()")
    class GetMyMembershipsTests {

        @Test
        @DisplayName("✅ Returns all memberships for a user")
        void getMyMemberships_returnsList() {
            when(membershipRepository.findByUserId(2L)).thenReturn(List.of(activeMembership));

            List<MembershipResponse> result = membershipService.getMyMemberships(regularUser);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getPlanName()).isEqualTo("Gold Plan");
        }

        @Test
        @DisplayName("✅ Returns empty list when user has no memberships")
        void getMyMemberships_empty() {
            when(membershipRepository.findByUserId(2L)).thenReturn(List.of());

            List<MembershipResponse> result = membershipService.getMyMemberships(regularUser);

            assertThat(result).isEmpty();
        }
    }

    // helper
    private EnrollMembershipRequest buildRequest(Long userId, String planName,
                                                  WorkoutType type, int months) {
        EnrollMembershipRequest req = new EnrollMembershipRequest();
        req.setUserId(userId);
        req.setPlanName(planName);
        req.setPrice(new BigDecimal("29.99"));
        req.setWorkoutType(type);
        req.setStartDate(LocalDate.now());
        req.setDurationMonths(months);
        return req;
    }
}
