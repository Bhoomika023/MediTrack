package com.meditrack.dao;

import com.meditrack.model.Medicine;
import com.meditrack.model.MedicineSchedule;
import com.meditrack.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * MedicineDAO handles all relational database operations for user medications
 * and their associated daily schedule timings using transactional integrity.
 */
public class MedicineDAO {

    private final MedicineScheduleDAO scheduleDAO = new MedicineScheduleDAO();

    /**
     * Adds a new medicine and its daily schedule times within a single database transaction.
     * If schedule creation fails, medicine insertion is rolled back.
     *
     * @param medicine      The medicine entity
     * @param scheduleTimes List of time strings (e.g. "09:00", "21:00")
     * @return true if successful, false otherwise
     */
    public boolean addMedicineWithSchedules(Medicine medicine, List<String> scheduleTimes) {
        if (medicine == null || medicine.getUserId() <= 0 || medicine.getMedicineName() == null
                || medicine.getDosage() == null || medicine.getStartDate() == null
                || scheduleTimes == null || scheduleTimes.isEmpty()) {
            return false;
        }

        String insertMedSql = "INSERT INTO medicines " +
                "(user_id, medicine_name, dosage, instructions, start_date, end_date, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        String insertSchedSql = "INSERT INTO medicine_schedules (medicine_id, scheduled_time, is_active) " +
                "VALUES (?, ?, TRUE)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Begin transaction

            // 1. Insert medicine record
            try (PreparedStatement psMed = conn.prepareStatement(insertMedSql, Statement.RETURN_GENERATED_KEYS)) {
                psMed.setInt(1, medicine.getUserId());
                psMed.setString(2, medicine.getMedicineName().trim());
                psMed.setString(3, medicine.getDosage().trim());

                if (medicine.getInstructions() != null && !medicine.getInstructions().trim().isEmpty()) {
                    psMed.setString(4, medicine.getInstructions().trim());
                } else {
                    psMed.setNull(4, Types.VARCHAR);
                }

                psMed.setDate(5, medicine.getStartDate());

                if (medicine.getEndDate() != null) {
                    psMed.setDate(6, medicine.getEndDate());
                } else {
                    psMed.setNull(6, Types.DATE);
                }

                psMed.setString(7, medicine.getStatus() != null ? medicine.getStatus() : Medicine.STATUS_ACTIVE);

                int affected = psMed.executeUpdate();
                if (affected == 0) {
                    conn.rollback();
                    return false;
                }

                try (ResultSet rs = psMed.getGeneratedKeys()) {
                    if (rs.next()) {
                        medicine.setMedicineId(rs.getInt(1));
                    } else {
                        conn.rollback();
                        return false;
                    }
                }
            }

            // 2. Insert distinct daily schedule times
            Set<String> uniqueTimes = new HashSet<>(scheduleTimes);
            try (PreparedStatement psSched = conn.prepareStatement(insertSchedSql)) {
                for (String timeStr : uniqueTimes) {
                    if (timeStr == null || timeStr.trim().isEmpty()) continue;
                    Time time = parseTime(timeStr);
                    if (time == null) continue;

                    psSched.setInt(1, medicine.getMedicineId());
                    psSched.setTime(2, time);
                    psSched.addBatch();
                }
                psSched.executeBatch();
            }

            conn.commit(); // Transaction success
            return true;

        } catch (SQLException e) {
            System.err.println("[MedicineDAO] Error inserting medicine with schedules: " + e.getMessage());
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    System.err.println("[MedicineDAO] Error on rollback: " + ex.getMessage());
                }
            }
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    System.err.println("[MedicineDAO] Error resetting auto-commit: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Retrieves all medicines for an authenticated user, with schedules attached.
     */
    public List<Medicine> getMedicinesByUserId(int userId) {
        List<Medicine> list = new ArrayList<>();
        String sql = "SELECT medicine_id, user_id, medicine_name, dosage, instructions, " +
                "start_date, end_date, status, created_at, updated_at " +
                "FROM medicines WHERE user_id = ? " +
                "ORDER BY CASE status WHEN 'ACTIVE' THEN 1 WHEN 'COMPLETED' THEN 2 ELSE 3 END, start_date DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Medicine m = mapRowToMedicine(rs);
                    m.setSchedules(scheduleDAO.getSchedulesByMedicineId(m.getMedicineId()));
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicineDAO] Error fetching user medicines: " + e.getMessage());
        }
        return list;
    }

    /**
     * Retrieves a single medicine by its ID verifying strict user ownership.
     */
    public Medicine getMedicineByIdAndUserId(int medicineId, int userId) {
        String sql = "SELECT medicine_id, user_id, medicine_name, dosage, instructions, " +
                "start_date, end_date, status, created_at, updated_at " +
                "FROM medicines WHERE medicine_id = ? AND user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, medicineId);
            ps.setInt(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Medicine m = mapRowToMedicine(rs);
                    m.setSchedules(scheduleDAO.getSchedulesByMedicineId(m.getMedicineId()));
                    return m;
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicineDAO] Error fetching medicine: " + e.getMessage());
        }
        return null;
    }

    /**
     * Updates an existing medicine and its schedules within a transaction.
     * Schedules removed by the user are deactivated (is_active = FALSE) rather than deleted,
     * to preserve all previous medication log history.
     */
    public boolean updateMedicineWithSchedules(Medicine medicine, List<String> newTimes) {
        if (medicine == null || medicine.getMedicineId() <= 0 || medicine.getUserId() <= 0
                || medicine.getMedicineName() == null || medicine.getDosage() == null
                || medicine.getStartDate() == null || newTimes == null || newTimes.isEmpty()) {
            return false;
        }

        String updateMedSql = "UPDATE medicines SET " +
                "medicine_name = ?, dosage = ?, instructions = ?, start_date = ?, end_date = ?, status = ? " +
                "WHERE medicine_id = ? AND user_id = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Begin transaction

            // 1. Update medicine details
            try (PreparedStatement psMed = conn.prepareStatement(updateMedSql)) {
                psMed.setString(1, medicine.getMedicineName().trim());
                psMed.setString(2, medicine.getDosage().trim());

                if (medicine.getInstructions() != null && !medicine.getInstructions().trim().isEmpty()) {
                    psMed.setString(3, medicine.getInstructions().trim());
                } else {
                    psMed.setNull(3, Types.VARCHAR);
                }

                psMed.setDate(4, medicine.getStartDate());

                if (medicine.getEndDate() != null) {
                    psMed.setDate(5, medicine.getEndDate());
                } else {
                    psMed.setNull(5, Types.DATE);
                }

                psMed.setString(6, medicine.getStatus());
                psMed.setInt(7, medicine.getMedicineId());
                psMed.setInt(8, medicine.getUserId());

                int affected = psMed.executeUpdate();
                if (affected == 0) {
                    conn.rollback();
                    return false;
                }
            }

            // 2. Manage schedule timings
            Set<Time> desiredTimes = new HashSet<>();
            for (String ts : newTimes) {
                Time t = parseTime(ts);
                if (t != null) desiredTimes.add(t);
            }

            // Fetch existing schedules from DB
            List<MedicineSchedule> existingSchedules = scheduleDAO.getSchedulesByMedicineId(medicine.getMedicineId());
            Set<Time> existingTimes = new HashSet<>();

            String deactivateSql = "UPDATE medicine_schedules SET is_active = FALSE WHERE schedule_id = ?";
            String reactivateSql = "UPDATE medicine_schedules SET is_active = TRUE WHERE schedule_id = ?";
            String insertSchedSql = "INSERT INTO medicine_schedules (medicine_id, scheduled_time, is_active) VALUES (?, ?, TRUE)";

            try (PreparedStatement psDeact = conn.prepareStatement(deactivateSql);
                 PreparedStatement psReact = conn.prepareStatement(reactivateSql)) {

                for (MedicineSchedule es : existingSchedules) {
                    Time esTime = es.getScheduledTime();
                    existingTimes.add(esTime);

                    if (!desiredTimes.contains(esTime)) {
                        // Deactivate schedules that are no longer selected
                        if (es.isActive()) {
                            psDeact.setInt(1, es.getScheduleId());
                            psDeact.addBatch();
                        }
                    } else {
                        // Reactivate if it was previously deactivated
                        if (!es.isActive()) {
                            psReact.setInt(1, es.getScheduleId());
                            psReact.addBatch();
                        }
                    }
                }
                psDeact.executeBatch();
                psReact.executeBatch();
            }

            // Insert new schedule times that were never in the table before
            try (PreparedStatement psInsert = conn.prepareStatement(insertSchedSql)) {
                for (Time dt : desiredTimes) {
                    if (!existingTimes.contains(dt)) {
                        psInsert.setInt(1, medicine.getMedicineId());
                        psInsert.setTime(2, dt);
                        psInsert.addBatch();
                    }
                }
                psInsert.executeBatch();
            }

            conn.commit(); // Transaction success
            return true;

        } catch (SQLException e) {
            System.err.println("[MedicineDAO] Error updating medicine with schedules: " + e.getMessage());
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    System.err.println("[MedicineDAO] Rollback error: " + ex.getMessage());
                }
            }
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    System.err.println("[MedicineDAO] Error closing connection: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Updates the status of a medicine (ACTIVE, COMPLETED, DISCONTINUED) with strict user isolation.
     */
    public boolean updateMedicineStatus(int medicineId, int userId, String newStatus) {
        String sql = "UPDATE medicines SET status = ? WHERE medicine_id = ? AND user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, newStatus);
            ps.setInt(2, medicineId);
            ps.setInt(3, userId);

            int affected = ps.executeUpdate();
            return affected > 0;

        } catch (SQLException e) {
            System.err.println("[MedicineDAO] Error updating status: " + e.getMessage());
            return false;
        }
    }

    /**
     * Counts active medicines for a specific user.
     */
    public int getActiveMedicineCountByUserId(int userId) {
        String sql = "SELECT COUNT(*) FROM medicines WHERE user_id = ? AND status = 'ACTIVE'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicineDAO] Error counting active medicines: " + e.getMessage());
        }
        return 0;
    }

    private Medicine mapRowToMedicine(ResultSet rs) throws SQLException {
        return new Medicine(
                rs.getInt("medicine_id"),
                rs.getInt("user_id"),
                rs.getString("medicine_name"),
                rs.getString("dosage"),
                rs.getString("instructions"),
                rs.getDate("start_date"),
                rs.getDate("end_date"),
                rs.getString("status"),
                rs.getTimestamp("created_at"),
                rs.getTimestamp("updated_at")
        );
    }

    public static Time parseTime(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) {
            return null;
        }
        String clean = timeStr.trim();
        if (clean.length() == 5) {
            clean += ":00";
        }
        try {
            return Time.valueOf(clean);
        } catch (IllegalArgumentException e) {
            System.err.println("[MedicineDAO] Invalid time format: " + timeStr);
            return null;
        }
    }
}
