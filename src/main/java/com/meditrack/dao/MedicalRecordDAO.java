package com.meditrack.dao;

import com.meditrack.model.MedicalRecord;
import com.meditrack.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * MedicalRecordDAO performs relational database operations on medical_records.
 * Every query is strictly parameterized using PreparedStatements and scoped with:
 * WHERE record_id = ? AND user_id = ? (or WHERE user_id = ?)
 * to ensure complete user isolation.
 */
public class MedicalRecordDAO {

    /**
     * Adds a new medical record for the authenticated user.
     *
     * @param record The medical record to persist
     * @return true if successfully inserted, false otherwise
     */
    public boolean addMedicalRecord(MedicalRecord record) {
        if (record == null || record.getUserId() <= 0 || record.getConditionName() == null || record.getVisitDate() == null) {
            return false;
        }

        String sql = "INSERT INTO medical_records " +
                "(user_id, condition_name, diagnosis, treatment, doctor_name, hospital_name, visit_date, notes) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, record.getUserId());
            ps.setString(2, record.getConditionName().trim());
            setNullableString(ps, 3, record.getDiagnosis());
            setNullableString(ps, 4, record.getTreatment());
            setNullableString(ps, 5, record.getDoctorName());
            setNullableString(ps, 6, record.getHospitalName());
            ps.setDate(7, record.getVisitDate());
            setNullableString(ps, 8, record.getNotes());

            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        record.setRecordId(rs.getInt(1));
                    }
                }
                return true;
            }
            return false;

        } catch (SQLException e) {
            System.err.println("[MedicalRecordDAO] Error adding medical record: " + e.getMessage());
            return false;
        }
    }

    /**
     * Retrieves all medical records belonging strictly to the specified user,
     * ordered by visit_date descending (newest first).
     *
     * @param userId The authenticated user ID
     * @return List of medical records
     */
    public List<MedicalRecord> getMedicalRecordsByUserId(int userId) {
        List<MedicalRecord> records = new ArrayList<>();
        String sql = "SELECT record_id, user_id, condition_name, diagnosis, treatment, " +
                "doctor_name, hospital_name, visit_date, notes, created_at, updated_at " +
                "FROM medical_records WHERE user_id = ? " +
                "ORDER BY visit_date DESC, record_id DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    records.add(mapRowToRecord(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicalRecordDAO] Error fetching medical records: " + e.getMessage());
        }
        return records;
    }

    /**
     * Retrieves a single medical record verifying BOTH record_id and user_id.
     *
     * @param recordId The unique record ID
     * @param userId   The authenticated user ID
     * @return MedicalRecord if found and owned by user, or null
     */
    public MedicalRecord getMedicalRecordByIdAndUserId(int recordId, int userId) {
        String sql = "SELECT record_id, user_id, condition_name, diagnosis, treatment, " +
                "doctor_name, hospital_name, visit_date, notes, created_at, updated_at " +
                "FROM medical_records WHERE record_id = ? AND user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, recordId);
            ps.setInt(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToRecord(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicalRecordDAO] Error fetching single record: " + e.getMessage());
        }
        return null;
    }

    /**
     * Updates an existing medical record verifying BOTH record_id and user_id.
     *
     * @param record The updated record data
     * @return true if updated, false otherwise
     */
    public boolean updateMedicalRecord(MedicalRecord record) {
        if (record == null || record.getRecordId() <= 0 || record.getUserId() <= 0
                || record.getConditionName() == null || record.getVisitDate() == null) {
            return false;
        }

        String sql = "UPDATE medical_records SET " +
                "condition_name = ?, diagnosis = ?, treatment = ?, doctor_name = ?, " +
                "hospital_name = ?, visit_date = ?, notes = ? " +
                "WHERE record_id = ? AND user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, record.getConditionName().trim());
            setNullableString(ps, 2, record.getDiagnosis());
            setNullableString(ps, 3, record.getTreatment());
            setNullableString(ps, 4, record.getDoctorName());
            setNullableString(ps, 5, record.getHospitalName());
            ps.setDate(6, record.getVisitDate());
            setNullableString(ps, 7, record.getNotes());

            // Strict user isolation
            ps.setInt(8, record.getRecordId());
            ps.setInt(9, record.getUserId());

            int affectedRows = ps.executeUpdate();
            return affectedRows > 0;

        } catch (SQLException e) {
            System.err.println("[MedicalRecordDAO] Error updating medical record: " + e.getMessage());
            return false;
        }
    }

    /**
     * Deletes a medical record verifying BOTH record_id and user_id.
     *
     * @param recordId The unique record ID to delete
     * @param userId   The authenticated user ID
     * @return true if deleted, false otherwise
     */
    public boolean deleteMedicalRecord(int recordId, int userId) {
        String sql = "DELETE FROM medical_records WHERE record_id = ? AND user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, recordId);
            ps.setInt(2, userId);

            int affectedRows = ps.executeUpdate();
            return affectedRows > 0;

        } catch (SQLException e) {
            System.err.println("[MedicalRecordDAO] Error deleting medical record: " + e.getMessage());
            return false;
        }
    }

    /**
     * Returns total count of medical records for an authenticated user.
     *
     * @param userId The authenticated user ID
     * @return Integer count of records
     */
    public int getMedicalRecordCountByUserId(int userId) {
        String sql = "SELECT COUNT(*) FROM medical_records WHERE user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicalRecordDAO] Error counting medical records: " + e.getMessage());
        }
        return 0;
    }

    private void setNullableString(PreparedStatement ps, int paramIndex, String value) throws SQLException {
        if (value != null && !value.trim().isEmpty()) {
            ps.setString(paramIndex, value.trim());
        } else {
            ps.setNull(paramIndex, Types.VARCHAR);
        }
    }

    private MedicalRecord mapRowToRecord(ResultSet rs) throws SQLException {
        return new MedicalRecord(
                rs.getInt("record_id"),
                rs.getInt("user_id"),
                rs.getString("condition_name"),
                rs.getString("diagnosis"),
                rs.getString("treatment"),
                rs.getString("doctor_name"),
                rs.getString("hospital_name"),
                rs.getDate("visit_date"),
                rs.getString("notes"),
                rs.getTimestamp("created_at"),
                rs.getTimestamp("updated_at")
        );
    }
}
