package com.meditrack.dao;

import com.meditrack.model.HealthActivity;
import com.meditrack.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HealthAnalyticsDAO aggregates healthcare statistics, medicine adherence,
 * appointment breakdown, and recent chronological health activities.
 * All queries strictly enforce user-level data isolation via `user_id`.
 */
public class HealthAnalyticsDAO {

    /**
     * Data Transfer Object for adherence statistics.
     */
    public static class AdherenceStats {
        private final int taken;
        private final int missed;
        private final int pending;
        private final int total;
        private final double adherenceRate; // -1 if not enough data

        public AdherenceStats(int taken, int missed, int pending) {
            this.taken = taken;
            this.missed = missed;
            this.pending = pending;
            this.total = taken + missed + pending;
            int completedOrMissed = taken + missed;
            if (completedOrMissed > 0) {
                this.adherenceRate = ((double) taken / completedOrMissed) * 100.0;
            } else {
                this.adherenceRate = -1.0; // Not enough data yet
            }
        }

        public int getTaken() {
            return taken;
        }

        public int getMissed() {
            return missed;
        }

        public int getPending() {
            return pending;
        }

        public int getTotal() {
            return total;
        }

        public double getAdherenceRate() {
            return adherenceRate;
        }

        public boolean hasData() {
            return adherenceRate >= 0;
        }

        public String getFormattedRate() {
            if (!hasData()) {
                return "Not enough data yet";
            }
            return String.format("%.1f%%", adherenceRate);
        }
    }

    /**
     * Calculates adherence statistics for the specified user within an optional date range.
     * Formula: (Taken / (Taken + Missed)) * 100
     */
    public AdherenceStats getMedicationAdherenceStats(int userId, LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT l.status, COUNT(*) as cnt " +
                "FROM medication_logs l " +
                "JOIN medicine_schedules s ON l.schedule_id = s.schedule_id " +
                "JOIN medicines m ON s.medicine_id = m.medicine_id " +
                "WHERE m.user_id = ? " +
                "AND (? IS NULL OR l.log_date >= ?) " +
                "AND (? IS NULL OR l.log_date <= ?) " +
                "GROUP BY l.status";

        int taken = 0;
        int missed = 0;
        int pending = 0;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            Date sqlStart = (startDate != null) ? Date.valueOf(startDate) : null;
            Date sqlEnd = (endDate != null) ? Date.valueOf(endDate) : null;

            ps.setDate(2, sqlStart);
            ps.setDate(3, sqlStart);
            ps.setDate(4, sqlEnd);
            ps.setDate(5, sqlEnd);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String status = rs.getString("status");
                    int count = rs.getInt("cnt");
                    if ("TAKEN".equalsIgnoreCase(status)) {
                        taken += count;
                    } else if ("MISSED".equalsIgnoreCase(status)) {
                        missed += count;
                    } else if ("PENDING".equalsIgnoreCase(status)) {
                        pending += count;
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[HealthAnalyticsDAO] Error calculating adherence: " + e.getMessage());
        }

        return new AdherenceStats(taken, missed, pending);
    }

    /**
     * Returns a breakdown of user medicines by status: [active, completed, discontinued, total].
     */
    public Map<String, Integer> getMedicineUsageBreakdown(int userId) {
        Map<String, Integer> map = new HashMap<>();
        map.put("ACTIVE", 0);
        map.put("COMPLETED", 0);
        map.put("DISCONTINUED", 0);
        map.put("TOTAL", 0);

        String sql = "SELECT status, COUNT(*) as cnt FROM medicines WHERE user_id = ? GROUP BY status";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                int total = 0;
                while (rs.next()) {
                    String status = rs.getString("status");
                    int count = rs.getInt("cnt");
                    if (status != null) {
                        map.put(status.toUpperCase(), count);
                    }
                    total += count;
                }
                map.put("TOTAL", total);
            }
        } catch (SQLException e) {
            System.err.println("[HealthAnalyticsDAO] Error fetching medicine breakdown: " + e.getMessage());
        }

        return map;
    }

    /**
     * Returns a breakdown of user appointments: [scheduled, completed, cancelled, total].
     */
    public Map<String, Integer> getAppointmentStats(int userId) {
        Map<String, Integer> map = new HashMap<>();
        map.put("SCHEDULED", 0);
        map.put("COMPLETED", 0);
        map.put("CANCELLED", 0);
        map.put("TOTAL", 0);

        String sql = "SELECT status, COUNT(*) as cnt FROM appointments WHERE user_id = ? GROUP BY status";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                int total = 0;
                while (rs.next()) {
                    String status = rs.getString("status");
                    int count = rs.getInt("cnt");
                    if (status != null) {
                        map.put(status.toUpperCase(), count);
                    }
                    total += count;
                }
                map.put("TOTAL", total);
            }
        } catch (SQLException e) {
            System.err.println("[HealthAnalyticsDAO] Error fetching appointment stats: " + e.getMessage());
        }

        return map;
    }

    /**
     * Returns overview information for medical records and uploaded documents.
     */
    public Map<String, Object> getMedicalRecordsAndDocumentsOverview(int userId) {
        Map<String, Object> overview = new HashMap<>();
        overview.put("recordCount", 0);
        overview.put("documentCount", 0);
        overview.put("mostRecentRecordDate", null);
        overview.put("mostRecentDocDate", null);

        String recordSql = "SELECT COUNT(*) as cnt, MAX(visit_date) as last_date FROM medical_records WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(recordSql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    overview.put("recordCount", rs.getInt("cnt"));
                    Date d = rs.getDate("last_date");
                    overview.put("mostRecentRecordDate", (d != null) ? d.toString() : "-");
                }
            }
        } catch (SQLException e) {
            System.err.println("[HealthAnalyticsDAO] Error fetching record overview: " + e.getMessage());
        }

        String docSql = "SELECT COUNT(*) as cnt, MAX(uploaded_at) as last_upload FROM medical_documents WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(docSql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    overview.put("documentCount", rs.getInt("cnt"));
                    Timestamp ts = rs.getTimestamp("last_upload");
                    overview.put("mostRecentDocDate", (ts != null) ? ts.toString().substring(0, 16) : "-");
                }
            }
        } catch (SQLException e) {
            System.err.println("[HealthAnalyticsDAO] Error fetching doc overview: " + e.getMessage());
        }

        return overview;
    }

    /**
     * Retrieves the latest chronological health activities (records, documents, appointments, medicines) for the user.
     */
    public List<HealthActivity> getRecentActivities(int userId, int limit) {
        List<HealthActivity> list = new ArrayList<>();
        if (limit <= 0) limit = 5;

        String sql = "(SELECT 'RECORD' as act_type, condition_name as title, " +
                "CONCAT('Clinical visit on ', DATE_FORMAT(visit_date, '%d %b %Y')) as description, created_at " +
                "FROM medical_records WHERE user_id = ?) " +
                "UNION ALL " +
                "(SELECT 'DOCUMENT' as act_type, original_filename as title, " +
                "CONCAT(document_type, ' document uploaded') as description, uploaded_at as created_at " +
                "FROM medical_documents WHERE user_id = ?) " +
                "UNION ALL " +
                "(SELECT 'APPOINTMENT' as act_type, CONCAT('Dr. ', doctor_name, ' (', status, ')') as title, " +
                "CONCAT('Appointment on ', DATE_FORMAT(appointment_date, '%d %b %Y'), ' at ', DATE_FORMAT(appointment_time, '%h:%i %p')) as description, created_at " +
                "FROM appointments WHERE user_id = ?) " +
                "UNION ALL " +
                "(SELECT 'MEDICINE' as act_type, medicine_name as title, " +
                "CONCAT('Prescribed dosage: ', dosage, ' [', status, ']') as description, created_at " +
                "FROM medicines WHERE user_id = ?) " +
                "ORDER BY created_at DESC " +
                "LIMIT ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            ps.setInt(4, userId);
            ps.setInt(5, limit);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HealthActivity act = new HealthActivity(
                            rs.getString("act_type"),
                            rs.getString("title"),
                            rs.getString("description"),
                            rs.getTimestamp("created_at")
                    );
                    list.add(act);
                }
            }
        } catch (SQLException e) {
            System.err.println("[HealthAnalyticsDAO] Error fetching recent activities: " + e.getMessage());
        }

        return list;
    }
}
