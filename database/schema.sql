-- =====================================================================
-- FitTrack - PowerFit Fitness Center Management System
-- MySQL 8.0+ Database Schema
-- =====================================================================

CREATE DATABASE IF NOT EXISTS fittrack_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE fittrack_db;

-- 1. Members Table
CREATE TABLE IF NOT EXISTS members (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    gender VARCHAR(20),
    date_of_birth DATE,
    address VARCHAR(255),
    joining_date DATE NOT NULL,
    height DOUBLE,
    weight DOUBLE,
    emergency_contact VARCHAR(100),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_members_status (status),
    INDEX idx_members_joining_date (joining_date)
) ENGINE=InnoDB;

-- 2. Trainers Table
CREATE TABLE IF NOT EXISTS trainers (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    specialization VARCHAR(80) NOT NULL,
    experience_years INT NOT NULL DEFAULT 0,
    salary DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    joining_date DATE NOT NULL,
    availability VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_trainers_status (status),
    INDEX idx_trainers_specialization (specialization)
) ENGINE=InnoDB;

-- 3. Users Table (Authentication & RBAC)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    member_id BIGINT NULL,
    trainer_id BIGINT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_member FOREIGN KEY (member_id) REFERENCES members(id) ON DELETE SET NULL,
    CONSTRAINT fk_users_trainer FOREIGN KEY (trainer_id) REFERENCES trainers(id) ON DELETE SET NULL,
    INDEX idx_users_role (role)
) ENGINE=InnoDB;

-- 4. Membership Plans Table
CREATE TABLE IF NOT EXISTS membership_plans (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(80) NOT NULL UNIQUE,
    duration_days INT NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 5. Memberships (Subscriptions) Table
CREATE TABLE IF NOT EXISTS memberships (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    plan_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    plan_price DECIMAL(10, 2) NOT NULL,
    paid_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    balance_amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    notes VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_memberships_member FOREIGN KEY (member_id) REFERENCES members(id),
    CONSTRAINT fk_memberships_plan FOREIGN KEY (plan_id) REFERENCES membership_plans(id),
    INDEX idx_memberships_member (member_id),
    INDEX idx_memberships_status_end (status, end_date),
    INDEX idx_memberships_payment_status (payment_status)
) ENGINE=InnoDB;

-- 6. Trainer Assignments Table
CREATE TABLE IF NOT EXISTS trainer_assignments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    trainer_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ta_member FOREIGN KEY (member_id) REFERENCES members(id),
    CONSTRAINT fk_ta_trainer FOREIGN KEY (trainer_id) REFERENCES trainers(id),
    INDEX idx_ta_member_status (member_id, status),
    INDEX idx_ta_trainer_status (trainer_id, status)
) ENGINE=InnoDB;

-- 7. Attendance Table
CREATE TABLE IF NOT EXISTS attendance (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    attendance_date DATE NOT NULL,
    check_in_time TIME NOT NULL,
    check_out_time TIME NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CHECKED_IN',
    corrected_by VARCHAR(120) NULL,
    correction_reason VARCHAR(255) NULL,
    corrected_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_attendance_member FOREIGN KEY (member_id) REFERENCES members(id),
    INDEX idx_attendance_date (attendance_date),
    INDEX idx_attendance_member_date (member_id, attendance_date)
) ENGINE=InnoDB;

-- 8. Attendance Audit Trail Table
CREATE TABLE IF NOT EXISTS attendance_audit_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    attendance_id BIGINT NOT NULL,
    previous_check_out TIME NULL,
    new_check_out TIME NOT NULL,
    corrected_by VARCHAR(120) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    corrected_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_attendance FOREIGN KEY (attendance_id) REFERENCES attendance(id),
    INDEX idx_audit_attendance (attendance_id)
) ENGINE=InnoDB;

-- 9. Payments Table (Immutable financial ledger)
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    membership_id BIGINT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    payment_date DATE NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    transaction_reference VARCHAR(100),
    payment_status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    payment_type VARCHAR(20) NOT NULL DEFAULT 'PAYMENT',
    related_payment_id BIGINT NULL,
    receipt_number VARCHAR(50) NOT NULL UNIQUE,
    notes VARCHAR(255),
    recorded_by VARCHAR(120),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_member FOREIGN KEY (member_id) REFERENCES members(id),
    CONSTRAINT fk_payments_membership FOREIGN KEY (membership_id) REFERENCES memberships(id),
    CONSTRAINT fk_payments_related FOREIGN KEY (related_payment_id) REFERENCES payments(id),
    INDEX idx_payments_date_status (payment_date, payment_status),
    INDEX idx_payments_member (member_id),
    INDEX idx_payments_membership (membership_id)
) ENGINE=InnoDB;

-- 10. Workout Plans Table
CREATE TABLE IF NOT EXISTS workout_plans (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    trainer_id BIGINT NOT NULL,
    workout_name VARCHAR(120) NOT NULL,
    workout_date DATE NOT NULL,
    instructions TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_wp_member FOREIGN KEY (member_id) REFERENCES members(id),
    CONSTRAINT fk_wp_trainer FOREIGN KEY (trainer_id) REFERENCES trainers(id),
    INDEX idx_wp_member (member_id),
    INDEX idx_wp_trainer (trainer_id)
) ENGINE=InnoDB;

-- 11. Workout Exercises Table
CREATE TABLE IF NOT EXISTS workout_exercises (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    workout_plan_id BIGINT NOT NULL,
    exercise_name VARCHAR(120) NOT NULL,
    sets INT NOT NULL,
    repetitions INT NOT NULL,
    rest_seconds INT NOT NULL DEFAULT 60,
    notes VARCHAR(255),
    CONSTRAINT fk_we_plan FOREIGN KEY (workout_plan_id) REFERENCES workout_plans(id) ON DELETE CASCADE,
    INDEX idx_we_plan (workout_plan_id)
) ENGINE=InnoDB;
