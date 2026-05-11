package com.gym.service;

import com.gym.dto.request.CreateManagerRequest;
import com.gym.dto.request.RegisterUserRequest;
import com.gym.dto.request.UpdateWorkoutTypeRequest;
import com.gym.dto.response.UserResponse;
import com.gym.entity.Trainer;
import com.gym.entity.User;
import com.gym.enums.Role;
import com.gym.enums.WorkoutType;
import com.gym.exception.AccessDeniedException;
import com.gym.exception.DuplicateResourceException;
import com.gym.exception.ResourceNotFoundException;
import com.gym.repository.TrainerRepository;
import com.gym.repository.UserRepository;
import com.gym.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService Tests")
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    private User adminUser;
    private User managerUser;
    private User regularUser;

    @BeforeEach
    void setUp() {
        adminUser = User.builder()
                .id(1L).username("admin").email("admin@gym.com")
                .fullName("Admin User").role(Role.ADMIN).enabled(true).build();

        managerUser = User.builder()
                .id(2L).username("manager1").email("manager@gym.com")
                .fullName("Manager One").role(Role.MANAGER).enabled(true).build();

        regularUser = User.builder()
                .id(3L).username("user1").email("user@gym.com")
                .fullName("Regular User").role(Role.USER)
                .workoutType(WorkoutType.GYM).createdBy(managerUser).enabled(true).build();
    }

    // ─────────────────────────────────────────────────────────────
    // createManager
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("createManager()")
    class CreateManagerTests {

        @Test
        @DisplayName("✅ Admin can create manager with unique username/email")
        void createManager_success() {
            CreateManagerRequest req = new CreateManagerRequest();
            req.setUsername("newmanager");
            req.setPassword("pass123");
            req.setEmail("newmgr@gym.com");
            req.setFullName("New Manager");

            when(userRepository.existsByUsername("newmanager")).thenReturn(false);
            when(userRepository.existsByEmail("newmgr@gym.com")).thenReturn(false);
            when(passwordEncoder.encode("pass123")).thenReturn("encoded_pass");

            User savedManager = User.builder()
                    .id(10L).username("newmanager").email("newmgr@gym.com")
                    .fullName("New Manager").role(Role.MANAGER).enabled(true).build();
            when(userRepository.save(any(User.class))).thenReturn(savedManager);

            UserResponse result = userService.createManager(req);

            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo("newmanager");
            assertThat(result.getRole()).isEqualTo(Role.MANAGER);
            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("❌ Throws DuplicateResourceException when username is taken")
        void createManager_duplicateUsername_throwsException() {
            CreateManagerRequest req = new CreateManagerRequest();
            req.setUsername("admin");
            req.setEmail("other@gym.com");
            req.setPassword("pass");
            req.setFullName("Someone");

            when(userRepository.existsByUsername("admin")).thenReturn(true);

            assertThatThrownBy(() -> userService.createManager(req))
                    .isInstanceOf(DuplicateResourceException.class)
                    .hasMessageContaining("Username already taken");

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("❌ Throws DuplicateResourceException when email is taken")
        void createManager_duplicateEmail_throwsException() {
            CreateManagerRequest req = new CreateManagerRequest();
            req.setUsername("uniqueuser");
            req.setEmail("admin@gym.com");
            req.setPassword("pass");
            req.setFullName("Someone");

            when(userRepository.existsByUsername("uniqueuser")).thenReturn(false);
            when(userRepository.existsByEmail("admin@gym.com")).thenReturn(true);

            assertThatThrownBy(() -> userService.createManager(req))
                    .isInstanceOf(DuplicateResourceException.class)
                    .hasMessageContaining("Email already registered");

            verify(userRepository, never()).save(any());
        }
    }

    // ─────────────────────────────────────────────────────────────
    // registerUser
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("registerUser()")
    class RegisterUserTests {

        @Test
        @DisplayName("✅ Manager registers a user with workout type")
        void registerUser_success() {
            RegisterUserRequest req = new RegisterUserRequest();
            req.setUsername("newuser");
            req.setPassword("pass123");
            req.setEmail("newuser@gym.com");
            req.setFullName("New User");
            req.setWorkoutType(WorkoutType.HOME_EXERCISES);

            when(userRepository.existsByUsername("newuser")).thenReturn(false);
            when(userRepository.existsByEmail("newuser@gym.com")).thenReturn(false);
            when(passwordEncoder.encode("pass123")).thenReturn("enc");

            User saved = User.builder()
                    .id(20L).username("newuser").email("newuser@gym.com")
                    .fullName("New User").role(Role.USER)
                    .workoutType(WorkoutType.HOME_EXERCISES)
                    .createdBy(managerUser).enabled(true).build();
            when(userRepository.save(any())).thenReturn(saved);

            UserResponse result = userService.registerUser(req, managerUser);

            assertThat(result.getRole()).isEqualTo(Role.USER);
            assertThat(result.getWorkoutType()).isEqualTo(WorkoutType.HOME_EXERCISES);
            assertThat(result.getCreatedById()).isEqualTo(managerUser.getId());
        }
    }

    // ─────────────────────────────────────────────────────────────
    // updateWorkoutType
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("updateWorkoutType()")
    class UpdateWorkoutTypeTests {

        @Test
        @DisplayName("✅ User can update their own workout type")
        void updateWorkoutType_ownRecord_success() {
            UpdateWorkoutTypeRequest req = new UpdateWorkoutTypeRequest();
            req.setWorkoutType(WorkoutType.OUTSIDE);

            when(userRepository.findById(3L)).thenReturn(Optional.of(regularUser));
            when(userRepository.save(any())).thenReturn(regularUser);

            UserResponse result = userService.updateWorkoutType(3L, req, regularUser);

            assertThat(regularUser.getWorkoutType()).isEqualTo(WorkoutType.OUTSIDE);
        }

        @Test
        @DisplayName("❌ User cannot update another user's workout type")
        void updateWorkoutType_otherUser_throwsAccessDenied() {
            UpdateWorkoutTypeRequest req = new UpdateWorkoutTypeRequest();
            req.setWorkoutType(WorkoutType.HOME_EXERCISES);

            User anotherUser = User.builder()
                    .id(99L).role(Role.USER).build();

            when(userRepository.findById(99L)).thenReturn(Optional.of(anotherUser));

            assertThatThrownBy(() -> userService.updateWorkoutType(99L, req, regularUser))
                    .isInstanceOf(AccessDeniedException.class)
                    .hasMessageContaining("own workout type");
        }

        @Test
        @DisplayName("✅ Admin can update any user's workout type")
        void updateWorkoutType_adminUpdatesOther_success() {
            UpdateWorkoutTypeRequest req = new UpdateWorkoutTypeRequest();
            req.setWorkoutType(WorkoutType.HOME_EXERCISES);

            when(userRepository.findById(3L)).thenReturn(Optional.of(regularUser));
            when(userRepository.save(any())).thenReturn(regularUser);

            assertThatNoException().isThrownBy(
                    () -> userService.updateWorkoutType(3L, req, adminUser));
        }
    }

    // ─────────────────────────────────────────────────────────────
    // assignTrainer
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("assignTrainer()")
    class AssignTrainerTests {

        @Test
        @DisplayName("✅ User assigns trainer to themselves")
        void assignTrainer_selfAssign_success() {
            Trainer trainer = Trainer.builder()
                    .id(5L).name("Trainer A").available(true).build();

            when(userRepository.findById(3L)).thenReturn(Optional.of(regularUser));
            when(trainerRepository.findById(5L)).thenReturn(Optional.of(trainer));
            when(userRepository.save(any())).thenReturn(regularUser);

            UserResponse result = userService.assignTrainer(3L, 5L, regularUser);

            assertThat(regularUser.getTrainer()).isEqualTo(trainer);
        }

        @Test
        @DisplayName("❌ Cannot assign unavailable trainer")
        void assignTrainer_unavailable_throwsException() {
            Trainer unavailableTrainer = Trainer.builder()
                    .id(6L).name("Busy Trainer").available(false).build();

            when(userRepository.findById(3L)).thenReturn(Optional.of(regularUser));
            when(trainerRepository.findById(6L)).thenReturn(Optional.of(unavailableTrainer));

            assertThatThrownBy(() -> userService.assignTrainer(3L, 6L, regularUser))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("unavailable");
        }

        @Test
        @DisplayName("❌ Throws ResourceNotFoundException for non-existent trainer")
        void assignTrainer_trainerNotFound_throwsException() {
            when(userRepository.findById(3L)).thenReturn(Optional.of(regularUser));
            when(trainerRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.assignTrainer(3L, 999L, regularUser))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Trainer not found");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // getMyStudents
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("getMyStudents()")
    class GetMyStudentsTests {

        @Test
        @DisplayName("✅ Manager gets their list of students")
        void getMyStudents_returnsStudents() {
            when(userRepository.findStudentsByManagerId(2L))
                    .thenReturn(List.of(regularUser));

            List<UserResponse> students = userService.getMyStudents(managerUser);

            assertThat(students).hasSize(1);
            assertThat(students.get(0).getUsername()).isEqualTo("user1");
        }

        @Test
        @DisplayName("✅ Returns empty list when manager has no students")
        void getMyStudents_empty() {
            when(userRepository.findStudentsByManagerId(2L)).thenReturn(List.of());

            List<UserResponse> students = userService.getMyStudents(managerUser);

            assertThat(students).isEmpty();
        }
    }

    // ─────────────────────────────────────────────────────────────
    // deleteUser
    // ─────────────────────────────────────────────────────────────
    @Nested
    @DisplayName("deleteUser()")
    class DeleteUserTests {

        @Test
        @DisplayName("✅ Admin deletes a regular user")
        void deleteUser_success() {
            when(userRepository.findById(3L)).thenReturn(Optional.of(regularUser));

            assertThatNoException().isThrownBy(() -> userService.deleteUser(3L));
            verify(userRepository).delete(regularUser);
        }

        @Test
        @DisplayName("❌ Cannot delete admin user")
        void deleteUser_admin_throwsAccessDenied() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));

            assertThatThrownBy(() -> userService.deleteUser(1L))
                    .isInstanceOf(AccessDeniedException.class)
                    .hasMessageContaining("Cannot delete admin");

            verify(userRepository, never()).delete(any());
        }

        @Test
        @DisplayName("❌ Throws ResourceNotFoundException for non-existent user")
        void deleteUser_notFound_throwsException() {
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.deleteUser(999L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
