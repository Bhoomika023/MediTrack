package com.meditrack.dao;

import com.meditrack.model.HealthProfile;
import com.meditrack.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

/**
 * HealthProfileDAO manages all database operations for personal health profiles.
 * Every SQL operation uses PreparedStatements and is strictly scoped to the authenticated user ID.
 */
public class HealthProfileDAO {

    /**
     * Checks if a health profile already exists for the given user.
     *
     * @param userId The unique user ID
     * @return true if a profile exists, false otherwise
     */
    public boolean profileExists(int userId) {
        String sql = "SELECT 1 FROM health_profiles WHERE user_id = ? LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("[HealthProfileDAO] Error checking profile existence: " + e.getMessage());
            return false;
        }
    }

    /**
     * Creates a new health profile for a user.
     *
     * @param profile The health profile to persist
     * @return true if successfully saved, false otherwise
     */
    public boolean createProfile(HealthProfile profile) {
        if (profile == null || profile.getUserId() <= 0 || profile.getFullName() == null) {
            return false;
        }

        String sql = "INSERT INTO health_profiles " +
                "(user_id, full_name, date_of_birth, gender, blood_group, phone, " +
                "emergency_contact_name, emergency_contact_number, allergies, existing_conditions, " +
                "height_cm, weight_kg) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, profile.getUserId());
            ps.setString(2, profile.getFullName().trim());

            if (profile.getDateOfBirth() != null) {
                ps.setDate(3, profile.getDateOfBirth());
            } else {
                ps.setNull(3, Types.DATE);
            }

            setNullableString(ps, 4, profile.getGender());
            setNullableString(ps, 5, profile.getBloodGroup());
            setNullableString(ps, 6, profile.getPhone());
            setNullableString(ps, 7, profile.getEmergencyContactName());
            setNullableString(ps, 8, profile.getEmergencyContactNumber());
            setNullableString(ps, 9, profile.getAllergies());
            setNullableString(ps, 10, profile.getExistingConditions());
            setNullableDecimal(ps, 11, profile.getHeightCm());
            setNullableDecimal(ps, 12, profile.getWeightKg());

            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        profile.setProfileId(rs.getInt(1));
                    }
                }
                return true;
            }
            return false;

        } catch (SQLException e) {
            System.err.println("[HealthProfileDAO] Error creating health profile: " + e.getMessage());
            return false;
        }
    }

    /**
     * Retrieves the health profile associated with the specified user ID.
     *
     * @param userId The unique user ID
     * @return HealthProfile if found, or null
     */
    public HealthProfile getProfileByUserId(int userId) {
        String sql = "SELECT profile_id, user_id, full_name, date_of_birth, gender, " +
                "blood_group, phone, emergency_contact_name, emergency_contact_number, " +
                "allergies, existing_conditions, height_cm, weight_kg, created_at, updated_at " +
                "FROM health_profiles WHERE user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToProfile(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[HealthProfileDAO] Error fetching health profile: " + e.getMessage());
        }
        return null;
    }

    /**
     * Updates an existing health profile scoped strictly to the authenticated user ID.
     *
     * @param profile The updated profile details
     * @return true if updated, false otherwise
     */
    public boolean updateProfile(HealthProfile profile) {
        if (profile == null || profile.getUserId() <= 0 || profile.getFullName() == null) {
            return false;
        }

        String sql = "UPDATE health_profiles SET " +
                "full_name = ?, date_of_birth = ?, gender = ?, blood_group = ?, phone = ?, " +
                "emergency_contact_name = ?, emergency_contact_number = ?, allergies = ?, existing_conditions = ?, " +
                "height_cm = ?, weight_kg = ? " +
                "WHERE user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, profile.getFullName().trim());

            if (profile.getDateOfBirth() != null) {
                ps.setDate(2, profile.getDateOfBirth());
            } else {
                ps.setNull(2, Types.DATE);
            }

            setNullableString(ps, 3, profile.getGender());
            setNullableString(ps, 4, profile.getBloodGroup());
            setNullableString(ps, 5, profile.getPhone());
            setNullableString(ps, 6, profile.getEmergencyContactName());
            setNullableString(ps, 7, profile.getEmergencyContactNumber());
            setNullableString(ps, 8, profile.getAllergies());
            setNullableString(ps, 9, profile.getExistingConditions());
            setNullableDecimal(ps, 10, profile.getHeightCm());
            setNullableDecimal(ps, 11, profile.getWeightKg());

            // Strict user isolation: WHERE user_id = ?
            ps.setInt(12, profile.getUserId());

            int rows = ps.executeUpdate();
            return rows > 0;

        } catch (SQLException e) {
            System.err.println("[HealthProfileDAO] Error updating health profile: " + e.getMessage());
            return false;
        }
    }

    private void setNullableString(PreparedStatement ps, int paramIndex, String value) throws SQLException {
        if (value != null && !value.trim().isEmpty()) {
            ps.setString(paramIndex, value.trim());
        } else {
            ps.setNull(paramIndex, Types.VARCHAR);
        }
    }

    private void setNullableDecimal(PreparedStatement ps, int paramIndex, Double value) throws SQLException {
        if (value != null && Double.isFinite(value)) {
            ps.setBigDecimal(paramIndex, BigDecimal.valueOf(value));
        } else {
            ps.setNull(paramIndex, Types.DECIMAL);
        }
    }

    private HealthProfile mapRowToProfile(ResultSet rs) throws SQLException {
        HealthProfile profile = new HealthProfile(
                rs.getInt("profile_id"),
                rs.getInt("user_id"),
                rs.getString("full_name"),
                rs.getDate("date_of_birth"),
                rs.getString("gender"),
                rs.getString("blood_group"),
                rs.getString("phone"),
                rs.getString("emergency_contact_name"),
                rs.getString("emergency_contact_number"),
                rs.getString("allergies"),
                rs.getString("existing_conditions"),
                rs.getTimestamp("created_at"),
                rs.getTimestamp("updated_at")
        );
        BigDecimal heightVal = rs.getBigDecimal("height_cm");
        BigDecimal weightVal = rs.getBigDecimal("weight_kg");
        profile.setHeightCm(heightVal != null ? heightVal.doubleValue() : null);
        profile.setWeightKg(weightVal != null ? weightVal.doubleValue() : null);
        return profile;
    }
}
