-- ============================================================================
-- MediTrack – Phase 1 Database Migration: Height & Weight for BMI Calculation
-- Database: meditrack_db
-- Safe, idempotent migration for MySQL 8.0: preserves all existing data and
-- does NOT drop or recreate the health_profiles table.
-- ============================================================================

USE meditrack_db;

DELIMITER $$

DROP PROCEDURE IF EXISTS add_bmi_columns_to_health_profiles$$
CREATE PROCEDURE add_bmi_columns_to_health_profiles()
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'health_profiles'
          AND COLUMN_NAME = 'height_cm'
    ) THEN
        ALTER TABLE health_profiles
            ADD COLUMN height_cm DECIMAL(5,2) NULL AFTER existing_conditions;
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'health_profiles'
          AND COLUMN_NAME = 'weight_kg'
    ) THEN
        ALTER TABLE health_profiles
            ADD COLUMN weight_kg DECIMAL(5,2) NULL AFTER height_cm;
    END IF;
END$$

DELIMITER ;

CALL add_bmi_columns_to_health_profiles();
DROP PROCEDURE IF EXISTS add_bmi_columns_to_health_profiles;

-- Verify updated table structure
DESCRIBE health_profiles;
