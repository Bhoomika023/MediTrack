-- ========================================================
-- MediTrack - Stage 4: Medical Records Table
-- Database: meditrack_db
-- ========================================================

USE meditrack_db;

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

-- Verify table creation
DESCRIBE medical_records;
