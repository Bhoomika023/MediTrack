package com.meditrack.dao;

import com.meditrack.model.Appointment;
import com.meditrack.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * AppointmentDAO handles database operations for doctor appointments and consultation history.
 * Enforces multi-tenant data isolation on all operations by strictly filtering on user_id.
 */
public class AppointmentDAO {

    /**
     * Inserts a new appointment for the user. Populates appointmentId upon success.
     */
    public boolean addAppointment(Appointment appointment) {
        String sql = "INSERT INTO appointments (user_id, doctor_name, specialization, hospital_name, " +
                "appointment_date, appointment_time, reason, notes, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, appointment.getUserId());
            ps.setString(2, appointment.getDoctorName().trim());

            if (appointment.getSpecialization() != null && !appointment.getSpecialization().trim().isEmpty()) {
                ps.setString(3, appointment.getSpecialization().trim());
            } else {
                ps.setNull(3, Types.VARCHAR);
            }

            if (appointment.getHospitalName() != null && !appointment.getHospitalName().trim().isEmpty()) {
                ps.setString(4, appointment.getHospitalName().trim());
            } else {
                ps.setNull(4, Types.VARCHAR);
            }

            ps.setDate(5, appointment.getAppointmentDate());
            ps.setTime(6, appointment.getAppointmentTime());

            if (appointment.getReason() != null && !appointment.getReason().trim().isEmpty()) {
                ps.setString(7, appointment.getReason().trim());
            } else {
                ps.setNull(7, Types.VARCHAR);
            }

            if (appointment.getNotes() != null && !appointment.getNotes().trim().isEmpty()) {
                ps.setString(8, appointment.getNotes().trim());
            } else {
                ps.setNull(8, Types.VARCHAR);
            }

            ps.setString(9, appointment.getStatus() != null ? appointment.getStatus() : Appointment.STATUS_SCHEDULED);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        appointment.setAppointmentId(rs.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error inserting appointment: " + e.getMessage());
        }
        return false;
    }

    /**
     * Retrieves an appointment by ID strictly enforcing user ownership.
     */
    public Appointment getAppointmentByIdAndUserId(int appointmentId, int userId) {
        String sql = "SELECT appointment_id, user_id, doctor_name, specialization, hospital_name, " +
                "appointment_date, appointment_time, reason, notes, status, created_at, updated_at " +
                "FROM appointments WHERE appointment_id = ? AND user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, appointmentId);
            ps.setInt(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToAppointment(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error fetching appointment by ID: " + e.getMessage());
        }
        return null;
    }

    /**
     * Retrieves all appointments for a user, sorted newest appointment date & time first.
     */
    public List<Appointment> getAllAppointmentsByUserId(int userId) {
        List<Appointment> list = new ArrayList<>();
        String sql = "SELECT appointment_id, user_id, doctor_name, specialization, hospital_name, " +
                "appointment_date, appointment_time, reason, notes, status, created_at, updated_at " +
                "FROM appointments WHERE user_id = ? " +
                "ORDER BY appointment_date DESC, appointment_time DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToAppointment(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error fetching all appointments: " + e.getMessage());
        }
        return list;
    }

    /**
     * Retrieves upcoming scheduled appointments (occurring today at or after current time, or in future dates).
     * Ordered by appointment date and time in ascending order (nearest first).
     */
    public List<Appointment> getUpcomingAppointments(int userId, LocalDate today, LocalTime now) {
        List<Appointment> list = new ArrayList<>();
        String sql = "SELECT appointment_id, user_id, doctor_name, specialization, hospital_name, " +
                "appointment_date, appointment_time, reason, notes, status, created_at, updated_at " +
                "FROM appointments " +
                "WHERE user_id = ? AND status = 'SCHEDULED' " +
                "AND (appointment_date > ? OR (appointment_date = ? AND appointment_time >= ?)) " +
                "ORDER BY appointment_date ASC, appointment_time ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(today));
            ps.setDate(3, Date.valueOf(today));
            ps.setTime(4, Time.valueOf(now));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToAppointment(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error fetching upcoming appointments: " + e.getMessage());
        }
        return list;
    }

    /**
     * Retrieves appointment history (Completed, Cancelled, and past Scheduled appointments).
     * Ordered by appointment date and time in descending order (newest first).
     */
    public List<Appointment> getAppointmentHistory(int userId, LocalDate today, LocalTime now) {
        List<Appointment> list = new ArrayList<>();
        String sql = "SELECT appointment_id, user_id, doctor_name, specialization, hospital_name, " +
                "appointment_date, appointment_time, reason, notes, status, created_at, updated_at " +
                "FROM appointments " +
                "WHERE user_id = ? AND (" +
                "status IN ('COMPLETED', 'CANCELLED') " +
                "OR (status = 'SCHEDULED' AND (appointment_date < ? OR (appointment_date = ? AND appointment_time < ?)))" +
                ") " +
                "ORDER BY appointment_date DESC, appointment_time DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(today));
            ps.setDate(3, Date.valueOf(today));
            ps.setTime(4, Time.valueOf(now));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToAppointment(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error fetching appointment history: " + e.getMessage());
        }
        return list;
    }

    /**
     * Returns the count of upcoming appointments for the user.
     */
    public int getUpcomingAppointmentCount(int userId, LocalDate today, LocalTime now) {
        String sql = "SELECT COUNT(*) FROM appointments " +
                "WHERE user_id = ? AND status = 'SCHEDULED' " +
                "AND (appointment_date > ? OR (appointment_date = ? AND appointment_time >= ?))";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(today));
            ps.setDate(3, Date.valueOf(today));
            ps.setTime(4, Time.valueOf(now));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error fetching upcoming appointment count: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Retrieves the single nearest upcoming appointment for dashboard display.
     */
    public Appointment getNearestUpcomingAppointment(int userId, LocalDate today, LocalTime now) {
        String sql = "SELECT appointment_id, user_id, doctor_name, specialization, hospital_name, " +
                "appointment_date, appointment_time, reason, notes, status, created_at, updated_at " +
                "FROM appointments " +
                "WHERE user_id = ? AND status = 'SCHEDULED' " +
                "AND (appointment_date > ? OR (appointment_date = ? AND appointment_time >= ?)) " +
                "ORDER BY appointment_date ASC, appointment_time ASC LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(today));
            ps.setDate(3, Date.valueOf(today));
            ps.setTime(4, Time.valueOf(now));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToAppointment(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error fetching nearest upcoming appointment: " + e.getMessage());
        }
        return null;
    }

    /**
     * Updates an existing scheduled appointment. Only scheduled appointments can be modified.
     */
    public boolean updateAppointment(Appointment appointment) {
        String sql = "UPDATE appointments SET doctor_name = ?, specialization = ?, hospital_name = ?, " +
                "appointment_date = ?, appointment_time = ?, reason = ?, notes = ? " +
                "WHERE appointment_id = ? AND user_id = ? AND status = 'SCHEDULED'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, appointment.getDoctorName().trim());

            if (appointment.getSpecialization() != null && !appointment.getSpecialization().trim().isEmpty()) {
                ps.setString(2, appointment.getSpecialization().trim());
            } else {
                ps.setNull(2, Types.VARCHAR);
            }

            if (appointment.getHospitalName() != null && !appointment.getHospitalName().trim().isEmpty()) {
                ps.setString(3, appointment.getHospitalName().trim());
            } else {
                ps.setNull(3, Types.VARCHAR);
            }

            ps.setDate(4, appointment.getAppointmentDate());
            ps.setTime(5, appointment.getAppointmentTime());

            if (appointment.getReason() != null && !appointment.getReason().trim().isEmpty()) {
                ps.setString(6, appointment.getReason().trim());
            } else {
                ps.setNull(6, Types.VARCHAR);
            }

            if (appointment.getNotes() != null && !appointment.getNotes().trim().isEmpty()) {
                ps.setString(7, appointment.getNotes().trim());
            } else {
                ps.setNull(7, Types.VARCHAR);
            }

            ps.setInt(8, appointment.getAppointmentId());
            ps.setInt(9, appointment.getUserId());

            int affected = ps.executeUpdate();
            return affected > 0;

        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error updating appointment: " + e.getMessage());
            return false;
        }
    }

    /**
     * Marks an appointment as CANCELLED. Preserves the appointment in database for historical record.
     */
    public boolean cancelAppointment(int appointmentId, int userId) {
        String sql = "UPDATE appointments SET status = 'CANCELLED' " +
                "WHERE appointment_id = ? AND user_id = ? AND status = 'SCHEDULED'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, appointmentId);
            ps.setInt(2, userId);

            int affected = ps.executeUpdate();
            return affected > 0;

        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error cancelling appointment: " + e.getMessage());
            return false;
        }
    }

    /**
     * Marks an appointment as COMPLETED and records consultation notes.
     */
    public boolean completeAppointment(int appointmentId, int userId, String consultationNotes) {
        String sql = "UPDATE appointments SET status = 'COMPLETED', notes = ? " +
                "WHERE appointment_id = ? AND user_id = ? AND status = 'SCHEDULED'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (consultationNotes != null && !consultationNotes.trim().isEmpty()) {
                ps.setString(1, consultationNotes.trim());
            } else {
                ps.setNull(1, Types.VARCHAR);
            }

            ps.setInt(2, appointmentId);
            ps.setInt(3, userId);

            int affected = ps.executeUpdate();
            return affected > 0;

        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error completing appointment: " + e.getMessage());
            return false;
        }
    }

    /**
     * Updates consultation notes for an existing appointment (whether completed or scheduled).
     */
    public boolean updateConsultationNotes(int appointmentId, int userId, String consultationNotes) {
        String sql = "UPDATE appointments SET notes = ? " +
                "WHERE appointment_id = ? AND user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (consultationNotes != null && !consultationNotes.trim().isEmpty()) {
                ps.setString(1, consultationNotes.trim());
            } else {
                ps.setNull(1, Types.VARCHAR);
            }

            ps.setInt(2, appointmentId);
            ps.setInt(3, userId);

            int affected = ps.executeUpdate();
            return affected > 0;

        } catch (SQLException e) {
            System.err.println("[AppointmentDAO] Error updating consultation notes: " + e.getMessage());
            return false;
        }
    }

    private Appointment mapRowToAppointment(ResultSet rs) throws SQLException {
        Appointment appt = new Appointment();
        appt.setAppointmentId(rs.getInt("appointment_id"));
        appt.setUserId(rs.getInt("user_id"));
        appt.setDoctorName(rs.getString("doctor_name"));
        appt.setSpecialization(rs.getString("specialization"));
        appt.setHospitalName(rs.getString("hospital_name"));
        appt.setAppointmentDate(rs.getDate("appointment_date"));
        appt.setAppointmentTime(rs.getTime("appointment_time"));
        appt.setReason(rs.getString("reason"));
        appt.setNotes(rs.getString("notes"));
        appt.setStatus(rs.getString("status"));
        appt.setCreatedAt(rs.getTimestamp("created_at"));
        appt.setUpdatedAt(rs.getTimestamp("updated_at"));
        return appt;
    }
}
