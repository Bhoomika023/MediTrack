package com.meditrack.dao;

import com.meditrack.model.MedicationLog;
import com.meditrack.util.DBConnection;
import com.meditrack.util.DateTimeUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * MedicationLogDAO handles creation, retrieval, and status updates of daily medication logs.
 * Guarantees idempotency and strict ownership validation.
 */
public class MedicationLogDAO {

    /**
     * Idempotently generates dose entries for today's date for all active medicines
     * within their valid start and end dates.
     * Uses database UNIQUE constraint on (schedule_id, log_date) to prevent duplicates.
     */
    public void generateTodayEntries(int userId, LocalDate today) {
        String querySchedulesSql = "SELECT s.schedule_id FROM medicine_schedules s " +
                "JOIN medicines m ON s.medicine_id = m.medicine_id " +
                "WHERE m.user_id = ? AND m.status = 'ACTIVE' AND s.is_active = TRUE " +
                "AND m.start_date <= ? AND (m.end_date IS NULL OR m.end_date >= ?)";

        // INSERT IGNORE ensures duplicate insert attempts are silently ignored
        String insertLogSql = "INSERT IGNORE INTO medication_logs (schedule_id, log_date, status) VALUES (?, ?, 'PENDING')";

        Date sqlToday = Date.valueOf(today);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement psQuery = conn.prepareStatement(querySchedulesSql)) {

            psQuery.setInt(1, userId);
            psQuery.setDate(2, sqlToday);
            psQuery.setDate(3, sqlToday);

            List<Integer> scheduleIds = new ArrayList<>();
            try (ResultSet rs = psQuery.executeQuery()) {
                while (rs.next()) {
                    scheduleIds.add(rs.getInt("schedule_id"));
                }
            }

            if (!scheduleIds.isEmpty()) {
                try (PreparedStatement psInsert = conn.prepareStatement(insertLogSql)) {
                    for (int sid : scheduleIds) {
                        psInsert.setInt(1, sid);
                        psInsert.setDate(2, sqlToday);
                        psInsert.addBatch();
                    }
                    psInsert.executeBatch();
                }
            }

        } catch (SQLException e) {
            System.err.println("[MedicationLogDAO] Error generating daily logs: " + e.getMessage());
        }
    }

    /**
     * Retrieves all today's dose log entries for the specified user, ordered by scheduled time.
     */
    public List<MedicationLog> getTodayLogsByUserId(int userId, LocalDate today) {
        List<MedicationLog> list = new ArrayList<>();
        String sql = "SELECT l.log_id, l.schedule_id, l.log_date, l.status, l.marked_at, l.created_at, " +
                "s.scheduled_time, m.medicine_id, m.medicine_name, m.dosage, m.instructions " +
                "FROM medication_logs l " +
                "JOIN medicine_schedules s ON l.schedule_id = s.schedule_id " +
                "JOIN medicines m ON s.medicine_id = m.medicine_id " +
                "WHERE m.user_id = ? AND l.log_date = ? " +
                "ORDER BY s.scheduled_time ASC, m.medicine_name ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(today));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToLog(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicationLogDAO] Error fetching today's logs: " + e.getMessage());
        }
        return list;
    }

    /**
     * Updates the status of a scheduled dose (TAKEN, MISSED, PENDING) strictly verifying user ownership.
     */
    public boolean updateDoseStatus(int logId, int userId, String newStatus) {
        LocalDateTime marked = MedicationLog.STATUS_TAKEN.equalsIgnoreCase(newStatus) ? DateTimeUtil.nowDateTime() : null;
        return updateDoseStatus(logId, userId, newStatus, marked);
    }

    /**
     * Updates the status of a scheduled dose (TAKEN, MISSED, PENDING) strictly verifying user ownership.
     */
    public boolean updateDoseStatus(int logId, int userId, String newStatus, LocalDateTime markedAt) {
        String sql = "UPDATE medication_logs l " +
                "JOIN medicine_schedules s ON l.schedule_id = s.schedule_id " +
                "JOIN medicines m ON s.medicine_id = m.medicine_id " +
                "SET l.status = ?, l.marked_at = ? " +
                "WHERE l.log_id = ? AND m.user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, newStatus);
            if (markedAt != null) {
                ps.setTimestamp(2, Timestamp.valueOf(markedAt));
            } else {
                ps.setNull(2, java.sql.Types.TIMESTAMP);
            }
            ps.setInt(3, logId);
            ps.setInt(4, userId);

            int affected = ps.executeUpdate();
            return affected > 0;

        } catch (SQLException e) {
            System.err.println("[MedicationLogDAO] Error updating dose status: " + e.getMessage());
            return false;
        }
    }

    /**
     * Retrieves a single medication dose log by ID and user ID for security and verification.
     */
    public MedicationLog getLogByIdAndUserId(int logId, int userId) {
        String sql = "SELECT l.log_id, l.schedule_id, l.log_date, l.status, l.marked_at, l.created_at, " +
                "s.scheduled_time, m.medicine_id, m.medicine_name, m.dosage, m.instructions " +
                "FROM medication_logs l " +
                "JOIN medicine_schedules s ON l.schedule_id = s.schedule_id " +
                "JOIN medicines m ON s.medicine_id = m.medicine_id " +
                "WHERE l.log_id = ? AND m.user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, logId);
            ps.setInt(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToLog(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicationLogDAO] Error fetching log by id: " + e.getMessage());
        }
        return null;
    }

    /**
     * Retrieves historical medication logs for a user, newest first.
     * Optionally filtered by a specific historical date.
     */
    public List<MedicationLog> getMedicationHistoryByUserId(int userId, LocalDate filterDate) {
        List<MedicationLog> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT l.log_id, l.schedule_id, l.log_date, l.status, l.marked_at, l.created_at, ")
                .append("s.scheduled_time, m.medicine_id, m.medicine_name, m.dosage, m.instructions ")
                .append("FROM medication_logs l ")
                .append("JOIN medicine_schedules s ON l.schedule_id = s.schedule_id ")
                .append("JOIN medicines m ON s.medicine_id = m.medicine_id ")
                .append("WHERE m.user_id = ? ");

        if (filterDate != null) {
            sql.append("AND l.log_date = ? ");
        }
        sql.append("ORDER BY l.log_date DESC, s.scheduled_time DESC, l.log_id DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            ps.setInt(1, userId);
            if (filterDate != null) {
                ps.setDate(2, Date.valueOf(filterDate));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToLog(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicationLogDAO] Error fetching medication history: " + e.getMessage());
        }
        return list;
    }

    /**
     * Calculates the daily dose statistics: [total, taken, pending, missed].
     */
    public int[] getTodayStatusCounts(int userId, LocalDate today) {
        int[] counts = new int[4]; // 0: total, 1: taken, 2: pending, 3: missed
        String sql = "SELECT l.status, COUNT(*) as cnt " +
                "FROM medication_logs l " +
                "JOIN medicine_schedules s ON l.schedule_id = s.schedule_id " +
                "JOIN medicines m ON s.medicine_id = m.medicine_id " +
                "WHERE m.user_id = ? AND l.log_date = ? " +
                "GROUP BY l.status";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(today));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String status = rs.getString("status");
                    int cnt = rs.getInt("cnt");
                    counts[0] += cnt; // total
                    if (MedicationLog.STATUS_TAKEN.equalsIgnoreCase(status)) {
                        counts[1] += cnt;
                    } else if (MedicationLog.STATUS_PENDING.equalsIgnoreCase(status)) {
                        counts[2] += cnt;
                    } else if (MedicationLog.STATUS_MISSED.equalsIgnoreCase(status)) {
                        counts[3] += cnt;
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicationLogDAO] Error counting daily status: " + e.getMessage());
        }
        return counts;
    }

    private MedicationLog mapRowToLog(ResultSet rs) throws SQLException {
        MedicationLog log = new MedicationLog(
                rs.getInt("log_id"),
                rs.getInt("schedule_id"),
                rs.getDate("log_date"),
                rs.getString("status"),
                rs.getTimestamp("marked_at"),
                rs.getTimestamp("created_at")
        );
        log.setMedicineId(rs.getInt("medicine_id"));
        log.setMedicineName(rs.getString("medicine_name"));
        log.setDosage(rs.getString("dosage"));
        log.setInstructions(rs.getString("instructions"));
        log.setScheduledTime(rs.getTime("scheduled_time"));
        return log;
    }
}

