package com.meditrack.dao;

import com.meditrack.model.MedicineSchedule;
import com.meditrack.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MedicineScheduleDAO handles database queries for daily medicine timings.
 */
public class MedicineScheduleDAO {

    /**
     * Retrieves all schedules (both active and inactive) for a specific medicine.
     */
    public List<MedicineSchedule> getSchedulesByMedicineId(int medicineId) {
        List<MedicineSchedule> list = new ArrayList<>();
        String sql = "SELECT schedule_id, medicine_id, scheduled_time, is_active, created_at " +
                "FROM medicine_schedules WHERE medicine_id = ? ORDER BY scheduled_time ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, medicineId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new MedicineSchedule(
                            rs.getInt("schedule_id"),
                            rs.getInt("medicine_id"),
                            rs.getTime("scheduled_time"),
                            rs.getBoolean("is_active"),
                            rs.getTimestamp("created_at")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicineScheduleDAO] Error fetching schedules: " + e.getMessage());
        }
        return list;
    }

    /**
     * Retrieves only currently active schedules for a specific medicine.
     */
    public List<MedicineSchedule> getActiveSchedulesByMedicineId(int medicineId) {
        List<MedicineSchedule> list = new ArrayList<>();
        String sql = "SELECT schedule_id, medicine_id, scheduled_time, is_active, created_at " +
                "FROM medicine_schedules WHERE medicine_id = ? AND is_active = TRUE ORDER BY scheduled_time ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, medicineId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new MedicineSchedule(
                            rs.getInt("schedule_id"),
                            rs.getInt("medicine_id"),
                            rs.getTime("scheduled_time"),
                            rs.getBoolean("is_active"),
                            rs.getTimestamp("created_at")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("[MedicineScheduleDAO] Error fetching active schedules: " + e.getMessage());
        }
        return list;
    }
}
