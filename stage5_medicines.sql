-- ========================================================
-- MediTrack - Stage 5: Medicine Management & Daily Reminders
-- Database: meditrack_db
-- ========================================================

USE meditrack_db;

-- 1. Medicines Table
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

-- 2. Medicine Schedules Table (one or more timings per medicine)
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

-- 3. Medication Logs Table (tracks each daily dose)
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

-- Verify table creation
DESCRIBE medicines;
DESCRIBE medicine_schedules;
DESCRIBE medication_logs;
