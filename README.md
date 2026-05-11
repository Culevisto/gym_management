# 🏋️ Gym Management System

A full-stack **Spring Boot** REST API for managing a gym — users, managers, trainers, memberships, and reviews — secured with **JWT** and role-based access control.

---

## 🧱 Tech Stack

| Layer        | Technology                          |
|--------------|-------------------------------------|
| Language     | Java 17                             |
| Framework    | Spring Boot 3.2                     |
| Security     | Spring Security + JWT (jjwt 0.11)   |
| Database     | PostgreSQL                          |
| ORM          | Spring Data JPA / Hibernate         |
| Build tool   | Maven                               |
| Testing      | JUnit 5 + Mockito + AssertJ         |
| Utilities    | Lombok, MapStruct                   |

---

## 📐 Architecture

```
com.gym
├── config/          — SecurityConfig, DataInitializer
├── controller/      — AuthController, AdminController, ManagerController,
│                      UserController, TrainerController, ReviewController
├── dto/
│   ├── request/     — LoginRequest, CreateManagerRequest, RegisterUserRequest,
│   │                  CreateTrainerRequest, UpdateTrainerRequest,
│   │                  EnrollMembershipRequest, ReviewRequest, UpdateWorkoutTypeRequest
│   └── response/    — ApiResponse<T>, AuthResponse, UserResponse,
│                      TrainerResponse, MembershipResponse, ReviewResponse
├── entity/          — User, Trainer, Membership, TrainerReview
├── enums/           — Role, WorkoutType, MembershipStatus
├── exception/       — ResourceNotFoundException, DuplicateResourceException,
│                      AccessDeniedException, GlobalExceptionHandler
├── repository/      — UserRepository, TrainerRepository,
│                      MembershipRepository, TrainerReviewRepository
├── security/        — JwtUtil, JwtAuthenticationFilter
└── service/
    ├── (interfaces) — UserService, TrainerService, MembershipService
    └── impl/        — UserServiceImpl, TrainerServiceImpl, MembershipServiceImpl,
                       ReviewService, AuthService, UserDetailsServiceImpl
```

---

## 🗄️ Database Tables

```
users           — admins, managers, regular users (self-referencing FK for hierarchy)
trainers        — trainer profiles linked to a manager
trainer_workout_types — collection table for trainer's workout type list
memberships     — plans enrolled per user
trainer_reviews — user reviews for trainers (1 per user per trainer)
```

**Relationships:**
- `User (MANAGER)` → creates → `User (USER)` (`created_by_id`)
- `User (USER)` → assigned to → `Trainer` (`trainer_id`)
- `Trainer` → managed by → `User (MANAGER)` (`manager_id`)
- `User` → has many → `Membership`
- `User` → writes many → `TrainerReview`
- `Trainer` → has many → `TrainerReview`

---

## 🔐 Security & Roles

| Role        | Permissions                                                                 |
|-------------|-----------------------------------------------------------------------------|
| **ADMIN**   | Everything. Creates managers. Views all data. Deletes users.                |
| **MANAGER** | Created by Admin (gets login/password). Registers users. Assigns trainers. Enrolls memberships. Manages own trainers. |
| **USER**    | Registered by Manager. Chooses workout type. Selects trainer. Views own memberships. Writes reviews. |

**Flow:**
1. Admin logs in → creates Manager (sets username + password)
2. Manager logs in → registers Users under their management
3. User logs in → chooses workout type (GYM / HOME_EXERCISES / OUTSIDE)
4. User/Manager assigns a trainer
5. Manager enrolls user in a membership plan
6. User writes a review for their trainer

---

## 🚀 Running the Project

### Prerequisites
- Java 17+
- Maven 3.8+
- PostgreSQL running locally

### 1. Create database
```sql
CREATE DATABASE gym_management;
```

Or run the full schema manually:
```bash
psql -U postgres -f schema.sql
```

### 2. Configure `application.yml`
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/gym_management
    username: postgres
    password: postgres
```

### 3. Run
```bash
mvn spring-boot:run
```

The app starts on **http://localhost:8080**

On first start, a default **admin** is auto-created:
- Username: `admin`
- Password: `admin123`

---

## 📡 API Endpoints

### 🔓 Auth (public)
| Method | URL               | Description              |
|--------|-------------------|--------------------------|
| POST   | `/api/auth/login` | Login — returns JWT token|

### 👑 Admin (`ROLE_ADMIN`)
| Method | URL                          | Description              |
|--------|------------------------------|--------------------------|
| POST   | `/api/admin/managers`        | Create a manager         |
| GET    | `/api/admin/managers`        | List all managers        |
| GET    | `/api/admin/users`           | List all users           |
| GET    | `/api/admin/users/search?q=` | Search users             |
| GET    | `/api/admin/users/{id}`      | Get user by ID           |
| DELETE | `/api/admin/users/{id}`      | Delete user              |
| GET    | `/api/admin/memberships`     | All memberships          |

### 🧑‍💼 Manager (`ROLE_MANAGER` or `ROLE_ADMIN`)
| Method | URL                                          | Description                    |
|--------|----------------------------------------------|--------------------------------|
| POST   | `/api/manager/users`                         | Register a user                |
| GET    | `/api/manager/users`                         | List my students               |
| POST   | `/api/manager/trainers/{tid}/assign/{uid}`   | Assign trainer to student      |
| POST   | `/api/manager/memberships`                   | Enroll student in plan         |
| GET    | `/api/manager/memberships`                   | View all enrolled memberships  |
| GET    | `/api/manager/trainers`                      | List my trainers               |
| DELETE | `/api/manager/memberships/{id}`              | Cancel a membership            |

### 👤 User (self-service)
| Method | URL                              | Description                        |
|--------|----------------------------------|------------------------------------|
| GET    | `/api/users/me`                  | Get own profile                    |
| PATCH  | `/api/users/me/workout-type`     | Choose GYM / HOME_EXERCISES / OUTSIDE |
| PATCH  | `/api/users/me/trainer/{tid}`    | Select a trainer                   |
| GET    | `/api/users/me/memberships`      | View own memberships               |
| DELETE | `/api/users/me/memberships/{id}` | Cancel own membership              |

### 🏋️ Trainers
| Method | URL                       | Description                                      |
|--------|---------------------------|--------------------------------------------------|
| GET    | `/api/trainers/search`    | 🌐 Public — search & filter (q, workoutType, minRating) |
| GET    | `/api/trainers/{id}/reviews` | 🌐 Public — view trainer reviews             |
| GET    | `/api/trainers`           | All trainers (authenticated)                     |
| GET    | `/api/trainers/top-rated` | Top rated trainers                               |
| GET    | `/api/trainers/{id}`      | Trainer detail                                   |
| POST   | `/api/trainers`           | Create trainer (MANAGER/ADMIN)                   |
| PUT    | `/api/trainers/{id}`      | Update trainer (MANAGER/ADMIN)                   |
| DELETE | `/api/trainers/{id}`      | Delete trainer (MANAGER/ADMIN)                   |

### ⭐ Reviews (`ROLE_USER`)
| Method | URL                  | Description              |
|--------|----------------------|--------------------------|
| POST   | `/api/reviews`       | Add review (1 per trainer)|
| PUT    | `/api/reviews/{id}`  | Update own review        |
| DELETE | `/api/reviews/{id}`  | Delete own review        |

---

## 📬 Example Requests

### Login
```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "admin123"
}
```

### Create Manager (Admin token required)
```http
POST /api/admin/managers
Authorization: Bearer <admin_token>
Content-Type: application/json

{
  "username": "manager1",
  "password": "mgr123",
  "email": "manager@gym.com",
  "fullName": "John Manager"
}
```

### Register User (Manager token required)
```http
POST /api/manager/users
Authorization: Bearer <manager_token>

{
  "username": "john_doe",
  "password": "user123",
  "email": "john@example.com",
  "fullName": "John Doe",
  "workoutType": "GYM"
}
```

### Search Trainers (public)
```http
GET /api/trainers/search?workoutType=GYM&minRating=4.0&q=cardio
```

### Add Review (User token)
```http
POST /api/reviews
Authorization: Bearer <user_token>

{
  "trainerId": 1,
  "rating": 5,
  "comment": "Excellent trainer, very motivating!"
}
```

---

## 🧪 Tests

Run all tests:
```bash
mvn test
```

Tests use **H2 in-memory** database (no PostgreSQL needed for testing).

### What is tested
| Test class             | What it covers                                               |
|------------------------|--------------------------------------------------------------|
| `UserServiceTest`      | createManager, registerUser, updateWorkoutType, assignTrainer, getMyStudents, deleteUser |
| `TrainerServiceTest`   | createTrainer, updateTrainer, deleteTrainer, getMyTrainers, searchAndFilter |
| `MembershipServiceTest`| enrollUser, cancelMembership, getMyMemberships, end-date calculation |
| `ReviewServiceTest`    | addReview, updateReview, deleteReview, getTrainerReviews     |

---

## ❓ Why Tests Matter

Unit tests are **not optional** in professional development. Here's why:

### 1. 🐛 Catch bugs before production
Tests verify that every path through your code works — including edge cases like "what happens if a manager tries to modify another manager's student?" Without tests, these bugs only surface when real users hit them.

### 2. 🔒 Enforce business rules
Your app has complex rules: managers can only manage their own students; users can only review a trainer once; you can't cancel an already-cancelled membership. Tests **lock these rules in**. If someone accidentally removes a permission check, the test fails immediately.

### 3. 🔄 Safe refactoring
When you change `UserServiceImpl`, tests tell you instantly if you broke something. Without tests, refactoring is guesswork.

### 4. 📄 Living documentation
Reading `UserServiceTest.updateWorkoutType_otherUser_throwsAccessDenied()` tells you exactly what the system should do — better than any comment.

### 5. 🚀 CI/CD pipelines
Every company runs `mvn test` in their deployment pipeline. If tests fail, the deployment stops. Tests are your safety net before code reaches production.
