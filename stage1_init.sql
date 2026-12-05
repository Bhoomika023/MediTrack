-- ============================================================================
-- MediTrack – Complete Database Initialization & Baseline Schema (Stage 1+)
-- Database: meditrack_db (MySQL 8.0+)
--
-- Execution Order for Incremental Setup on a Fresh Database:
--   Option A (All-in-One Baseline):
--     Run this file (`stage1_init.sql`) once. It creates `meditrack_db` and all
--     current application tables, indexes, and foreign keys cleanly.
--
--   Option B (Stage-by-Stage Incremental Setup):
--     1. stage1_init.sql              (creates database & baseline tables)
--     2. stage2_users.sql             (users)
--     3. stage3_health_profiles.sql   (health_profiles)
--     4. stage4_medical_records.sql   (medical_records)
--     5. stage5_medicines.sql         (medicines, medicine_schedules, medication_logs)
--     6. stage6_appointments.sql      (appointments)
--     7. stage7_medical_documents.sql (medical_documents)
--     8. phase1_health_profile_bmi.sql (safe idempotent BMI columns height_cm, weight_kg)
--
-- Notes:
-- - All CREATE TABLE statements use IF NOT EXISTS matching the exact
--   incremental stage scripts so running Option B after Option A causes no conflicts.
-- - Do NOT store a separate BMI column; BMI is dynamically computed at runtime
--   from `height_cm` and `weight_kg`.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS meditrack_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE meditrack_db;

-- 1. Users Table (Stage 2)
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Personal Health Profiles Table (Stage 3 + Phase 1 Height & Weight)
CREATE TABLE IF NOT EXISTS health_profiles (
    profile_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    date_of_birth DATE NULL,
    gender VARCHAR(30) NULL,
    blood_group VARCHAR(5) NULL,
    phone VARCHAR(15) NULL,
    emergency_contact_name VARCHAR(100) NULL,
    emergency_contact_number VARCHAR(15) NULL,
    allergies TEXT NULL,
    existing_conditions TEXT NULL,
    height_cm DECIMAL(5,2) NULL,
    weight_kg DECIMAL(5,2) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_health_profile_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Medical Records Table (Stage 4)
CREATE TABLE IF NOT EXISTS medical_records (
    record_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    condition_name VARCHAR(150) NOT NULL,
    diagnosis TEXT NULL,
    treatment TEXT NULL,
    doctor_name VARCHAR(100) NULL,
    hospital_name VARCHAR(150) NULL,
    visit_date DATE NOT NULL,
    notes TEXT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_medical_records_user_id (user_id),
    CONSTRAINT fk_medical_records_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Medicines Table (Stage 5)
CREATE TABLE IF NOT EXISTS medicines (
    medicine_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    medicine_name VARCHAR(150) NOT NULL,
    dosage VARCHAR(100) NOT NULL,
    instructions TEXT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_medicines_user_id (user_id),
    CONSTRAINT fk_medicines_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Medicine Schedules Table (Stage 5)
CREATE TABLE IF NOT EXISTS medicine_schedules (
    schedule_id INT AUTO_INCREMENT PRIMARY KEY,
    medicine_id INT NOT NULL,
    scheduled_time TIME NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_medicine_schedules_medicine_id (medicine_id),
    CONSTRAINT fk_schedules_medicine FOREIGN KEY (medicine_id) REFERENCES medicines(medicine_id) ON DELETE CASCADE,
    CONSTRAINT uq_medicine_schedule_time UNIQUE (medicine_id, scheduled_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Medication Logs Table (Stage 5)
CREATE TABLE IF NOT EXISTS medication_logs (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    schedule_id INT NOT NULL,
    log_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    marked_at DATETIME NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_medication_logs_date (log_date),
    CONSTRAINT fk_logs_schedule FOREIGN KEY (schedule_id) REFERENCES medicine_schedules(schedule_id) ON DELETE CASCADE,
    CONSTRAINT uq_schedule_log_date UNIQUE (schedule_id, log_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Doctor Appointments Table (Stage 6)
CREATE TABLE IF NOT EXISTS appointments (
    appointment_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    doctor_name VARCHAR(100) NOT NULL,
    specialization VARCHAR(100) NULL,
    hospital_name VARCHAR(150) NULL,
    appointment_date DATE NOT NULL,
    appointment_time TIME NOT NULL,
    reason TEXT NULL,
    notes TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_appt_user (user_id),
    INDEX idx_appt_date_time (appointment_date, appointment_time),
    CONSTRAINT fk_appt_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Medical Documents Table (Stage 7)
CREATE TABLE IF NOT EXISTS medical_documents (
    document_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    record_id INT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL,
    document_type VARCHAR(50) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    description VARCHAR(500) NULL,
    uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_doc_user (user_id),
    INDEX idx_doc_record (record_id),
    INDEX idx_doc_uploaded (uploaded_at),
    CONSTRAINT fk_doc_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_doc_record FOREIGN KEY (record_id) REFERENCES medical_records(record_id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SHOW TABLES;
