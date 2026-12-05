-- ============================================================================
-- MediTrack – Stage 7 Database Schema: Medical Document Upload & Management
-- Target Database: meditrack_db
-- ============================================================================

USE meditrack_db;

-- Create medical_documents table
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
