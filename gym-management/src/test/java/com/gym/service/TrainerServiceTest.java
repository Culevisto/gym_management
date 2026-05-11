package com.gym.service;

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
import com.gym.service.impl.TrainerServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TrainerService Tests")
class TrainerServiceTest {

    @Mock private TrainerRepository trainerRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private TrainerServiceImpl trainerService;

    private User managerUser;
    private User anotherManager;
    private User adminUser;
    private Trainer trainer;

    @BeforeEach
    void setUp() {
        managerUser = User.builder()
                .id(1L).username("manager1").fullName("Manager One")
                .role(Role.MANAGER).enabled(true).build();

        anotherManager = User.builder()
                .id(2L).username("manager2").fullName("Manager Two")
                .role(Role.MANAGER).enabled(true).build();

        adminUser = User.builder()
                .id(3L).username("admin").role(Role.ADMIN).enabled(true).build();

        trainer = Trainer.builder()
                .id(10L).name("Trainer Alpha").email("alpha@gym.com")
                .specialization("Cardio").workoutTypes(List.of(WorkoutType.GYM))
                .averageRating(4.5).reviewCount(10).available(true)
                .manager(managerUser).build();
    }

    // ─────────────────────────────────────────────────────────────
    // createTrainer
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("createTrainer()")
    class CreateTrainerTests {

        @Test
        @DisplayName("✅ Manager creates trainer successfully")
        void createTrainer_success() {
            CreateTrainerRequest req = new CreateTrainerRequest();
            req.setName("New Trainer");
            req.setEmail("new@gym.com");
            req.setSpecialization("Strength");
            req.setWorkoutTypes(List.of(WorkoutType.GYM, WorkoutType.HOME_EXERCISES));
            req.setYearsExperience(3);
            req.setHourlyRate(50.0);

            when(trainerRepository.existsByEmail("new@gym.com")).thenReturn(false);
            when(trainerRepository.save(any())).thenReturn(
                    Trainer.builder().id(99L).name("New Trainer").email("new@gym.com")
                            .workoutTypes(req.getWorkoutTypes())
                            .averageRating(0.0).reviewCount(0)
                            .available(true).manager(managerUser).build());

            TrainerResponse result = trainerService.createTrainer(req, managerUser);

            assertThat(result).isNotNull();
            assertThat(result.getName()).isEqualTo("New Trainer");
            assertThat(result.getManagerId()).isEqualTo(managerUser.getId());
            verify(trainerRepository).save(any(Trainer.class));
        }

        @Test
        @DisplayName("❌ Throws DuplicateResourceException for duplicate email")
        void createTrainer_duplicateEmail_throwsException() {
            CreateTrainerRequest req = new CreateTrainerRequest();
            req.setName("Dup");
            req.setEmail("alpha@gym.com");
            req.setWorkoutTypes(List.of(WorkoutType.GYM));

            when(trainerRepository.existsByEmail("alpha@gym.com")).thenReturn(true);

            assertThatThrownBy(() -> trainerService.createTrainer(req, managerUser))
                    .isInstanceOf(DuplicateResourceException.class)
                    .hasMessageContaining("already exists");

            verify(trainerRepository, never()).save(any());
        }
    }

    // ─────────────────────────────────────────────────────────────
    // updateTrainer
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("updateTrainer()")
    class UpdateTrainerTests {

        @Test
        @DisplayName("✅ Manager updates their own trainer")
        void updateTrainer_ownTrainer_success() {
            UpdateTrainerRequest req = new UpdateTrainerRequest();
            req.setName("Trainer Alpha Updated");
            req.setHourlyRate(60.0);

            when(trainerRepository.findById(10L)).thenReturn(Optional.of(trainer));
            when(trainerRepository.save(any())).thenReturn(trainer);

            TrainerResponse result = trainerService.updateTrainer(10L, req, managerUser);

            assertThat(trainer.getName()).isEqualTo("Trainer Alpha Updated");
            assertThat(trainer.getHourlyRate()).isEqualTo(60.0);
        }

        @Test
        @DisplayName("❌ Manager cannot update another manager's trainer")
        void updateTrainer_notOwner_throwsAccessDenied() {
            UpdateTrainerRequest req = new UpdateTrainerRequest();
            req.setName("Hacked Name");

            when(trainerRepository.findById(10L)).thenReturn(Optional.of(trainer));
            // trainer.manager = managerUser (id=1), anotherManager.id=2

            assertThatThrownBy(() -> trainerService.updateTrainer(10L, req, anotherManager))
                    .isInstanceOf(AccessDeniedException.class);
        }

        @Test
        @DisplayName("✅ Admin can update any trainer regardless of manager")
        void updateTrainer_adminUpdatesAny_success() {
            UpdateTrainerRequest req = new UpdateTrainerRequest();
            req.setAvailable(false);

            when(trainerRepository.findById(10L)).thenReturn(Optional.of(trainer));
            when(trainerRepository.save(any())).thenReturn(trainer);

            assertThatNoException().isThrownBy(
                    () -> trainerService.updateTrainer(10L, req, adminUser));
        }

        @Test
        @DisplayName("❌ Throws ResourceNotFoundException for non-existent trainer")
        void updateTrainer_notFound_throwsException() {
            when(trainerRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> trainerService.updateTrainer(999L, new UpdateTrainerRequest(), managerUser))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ─────────────────────────────────────────────────────────────
    // deleteTrainer
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("deleteTrainer()")
    class DeleteTrainerTests {

        @Test
        @DisplayName("✅ Manager deletes their own trainer")
        void deleteTrainer_ownTrainer_success() {
            when(trainerRepository.findById(10L)).thenReturn(Optional.of(trainer));

            assertThatNoException().isThrownBy(() -> trainerService.deleteTrainer(10L, managerUser));
            verify(trainerRepository).delete(trainer);
        }

        @Test
        @DisplayName("❌ Manager cannot delete another manager's trainer")
        void deleteTrainer_notOwner_throwsAccessDenied() {
            when(trainerRepository.findById(10L)).thenReturn(Optional.of(trainer));

            assertThatThrownBy(() -> trainerService.deleteTrainer(10L, anotherManager))
                    .isInstanceOf(AccessDeniedException.class);

            verify(trainerRepository, never()).delete(any());
        }
    }

    // ─────────────────────────────────────────────────────────────
    // getMyTrainers
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("getMyTrainers()")
    class GetMyTrainersTests {

        @Test
        @DisplayName("✅ Manager gets their trainers list")
        void getMyTrainers_success() {
            when(trainerRepository.findByManagerId(1L)).thenReturn(List.of(trainer));

            List<TrainerResponse> result = trainerService.getMyTrainers(managerUser);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo("Trainer Alpha");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // searchAndFilter
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("searchAndFilter()")
    class SearchTests {

        @Test
        @DisplayName("✅ Returns trainers matching search query")
        void search_byQuery_returnsResults() {
            when(trainerRepository.searchAndFilter("Cardio", null, null))
                    .thenReturn(List.of(trainer));

            List<TrainerResponse> result = trainerService.searchAndFilter("Cardio", null, null);

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("✅ Returns trainers filtered by workout type")
        void search_byWorkoutType_returnsResults() {
            when(trainerRepository.searchAndFilter(null, WorkoutType.GYM, null))
                    .thenReturn(List.of(trainer));

            List<TrainerResponse> result = trainerService.searchAndFilter(null, WorkoutType.GYM, null);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getWorkoutTypes()).contains(WorkoutType.GYM);
        }

        @Test
        @DisplayName("✅ Returns empty list when no match found")
        void search_noMatch_returnsEmpty() {
            when(trainerRepository.searchAndFilter("nonexistent", null, null))
                    .thenReturn(List.of());

            List<TrainerResponse> result = trainerService.searchAndFilter("nonexistent", null, null);

            assertThat(result).isEmpty();
        }
    }
}
