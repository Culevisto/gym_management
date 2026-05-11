-- ============================================================
-- GYM MANAGEMENT SYSTEM — PostgreSQL Schema
-- Run this manually if you prefer not to use ddl-auto=update
-- ============================================================

CREATE DATABASE gym_management;
\c gym_management;

-- USERS table (covers admins, managers, and regular users)
CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password      VARCHAR(255) NOT NULL,
    email         VARCHAR(100) NOT NULL UNIQUE,
    full_name     VARCHAR(100),
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN','MANAGER','USER')),
    workout_type  VARCHAR(20)  CHECK (workout_type IN ('GYM','HOME_EXERCISES','OUTSIDE')),
    phone         VARCHAR(20),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by_id BIGINT       REFERENCES users(id) ON DELETE SET NULL,
    trainer_id    BIGINT,          -- FK added after trainers table
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- TRAINERS table
CREATE TABLE trainers (
    id               BIGSERIAL PRIMARY KEY,
    name             VARCHAR(100) NOT NULL,
    email            VARCHAR(100) NOT NULL UNIQUE,
    phone            VARCHAR(20),
    bio              TEXT,
    specialization   VARCHAR(100),
    years_experience INT,
    hourly_rate      NUMERIC(10,2),
    average_rating   NUMERIC(3,1) DEFAULT 0.0,
    review_count     INT          DEFAULT 0,
    available        BOOLEAN      NOT NULL DEFAULT TRUE,
    manager_id       BIGINT       REFERENCES users(id) ON DELETE SET NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Workout types per trainer (many-to-many via collection table)
CREATE TABLE trainer_workout_types (
    trainer_id   BIGINT      NOT NULL REFERENCES trainers(id) ON DELETE CASCADE,
    workout_type VARCHAR(20) NOT NULL CHECK (workout_type IN ('GYM','HOME_EXERCISES','OUTSIDE')),
    PRIMARY KEY (trainer_id, workout_type)
);

-- Add FK from users → trainers (after trainers table exists)
ALTER TABLE users
    ADD CONSTRAINT fk_users_trainer
    FOREIGN KEY (trainer_id) REFERENCES trainers(id) ON DELETE SET NULL;

-- MEMBERSHIPS table
CREATE TABLE memberships (
    id              BIGSERIAL PRIMARY KEY,
    plan_name       VARCHAR(100)   NOT NULL,
    price           NUMERIC(10,2)  NOT NULL,
    workout_type    VARCHAR(20)    NOT NULL CHECK (workout_type IN ('GYM','HOME_EXERCISES','OUTSIDE')),
    status          VARCHAR(20)    NOT NULL CHECK (status IN ('ACTIVE','EXPIRED','PENDING','CANCELLED')),
    start_date      DATE           NOT NULL,
    end_date        DATE           NOT NULL,
    duration_months INT            NOT NULL,
    user_id         BIGINT         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    enrolled_by_id  BIGINT         REFERENCES users(id) ON DELETE SET NULL,
    created_at      TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP      NOT NULL DEFAULT NOW()
);

-- TRAINER REVIEWS table
CREATE TABLE trainer_reviews (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT  NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    trainer_id  BIGINT  NOT NULL REFERENCES trainers(id) ON DELETE CASCADE,
    rating      INT     NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment     VARCHAR(500),
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, trainer_id)   -- one review per user per trainer
);

-- Indexes for common lookups
CREATE INDEX idx_users_role         ON users(role);
CREATE INDEX idx_users_created_by   ON users(created_by_id);
CREATE INDEX idx_users_trainer      ON users(trainer_id);
CREATE INDEX idx_trainers_manager   ON trainers(manager_id);
CREATE INDEX idx_memberships_user   ON memberships(user_id);
CREATE INDEX idx_memberships_status ON memberships(status);
CREATE INDEX idx_reviews_trainer    ON trainer_reviews(trainer_id);
