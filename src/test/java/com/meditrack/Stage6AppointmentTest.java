package com.meditrack;

import com.meditrack.dao.AppointmentDAO;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.Appointment;
import com.meditrack.model.User;
import com.meditrack.util.DBConnection;
import com.meditrack.util.PasswordUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Automated test suite for Stage 6: Doctor Appointment & Consultation Management.
 * Tests CRUD operations, ascending upcoming sorting, descending history sorting,
 * consultation notes recording, status transitions, and cross-user security isolation.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class Stage6AppointmentTest {

    private static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");

    private static UserDAO userDAO;
    private static AppointmentDAO appointmentDAO;

    private static User userA;
    private static User userB;

    private static int apptA1_id;
    private static int apptA2_id;
    private static int apptB1_id;

    private static LocalDate today;
    private static LocalTime now;

    @BeforeAll
    public static void setup() {
        userDAO = new UserDAO();
        appointmentDAO = new AppointmentDAO();
        today = LocalDate.now(INDIA_ZONE);
        now = LocalTime.now(INDIA_ZONE);

        // Ensure database table exists
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "CREATE TABLE IF NOT EXISTS appointments (" +
                             "appointment_id INT AUTO_INCREMENT PRIMARY KEY, " +
                             "user_id INT NOT NULL, " +
                             "doctor_name VARCHAR(100) NOT NULL, " +
                             "specialization VARCHAR(100) NULL, " +
                             "hospital_name VARCHAR(150) NULL, " +
                             "appointment_date DATE NOT NULL, " +
                             "appointment_time TIME NOT NULL, " +
                             "reason TEXT NULL, " +
                             "notes TEXT NULL, " +
                             "status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED', " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, " +
                             "INDEX idx_appt_user (user_id), " +
                             "INDEX idx_appt_date_time (appointment_date, appointment_time), " +
                             "CONSTRAINT fk_appt_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                             ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;"
             )) {
            ps.execute();
        } catch (SQLException e) {
            System.err.println("Setup notice: " + e.getMessage());
        }

        // Create isolated test users
        String suffixA = UUID.randomUUID().toString().substring(0, 8);
        String suffixB = UUID.randomUUID().toString().substring(0, 8);

        userA = new User("Stage6 DoctorTester A", "user6a_" + suffixA + "@testmeditrack.com",
                PasswordUtil.hashPassword("Password@123"));
        userB = new User("Stage6 DoctorTester B", "user6b_" + suffixB + "@testmeditrack.com",
                PasswordUtil.hashPassword("Password@123"));

        userDAO.registerUser(userA);
        userDAO.registerUser(userB);

        userA = userDAO.getUserByEmail(userA.getEmail());
        userB = userDAO.getUserByEmail(userB.getEmail());
    }

    // -------------------------------------------------------------
    // Test 1: Model & Status Helpers
    // -------------------------------------------------------------
    @Test
    @Order(1)
    @DisplayName("Test 1: Appointment model status, time formatting, and upcoming helpers")
    public void testModelAndHelpers() {
        Appointment appt = new Appointment();
        appt.setAppointmentDate(Date.valueOf(today.plusDays(2)));
        appt.setAppointmentTime(Time.valueOf("14:30:00"));
        appt.setStatus(Appointment.STATUS_SCHEDULED);

        assertTrue(appt.isScheduled());
        assertFalse(appt.isCompleted());
        assertFalse(appt.isCancelled());
        assertEquals("02:30 PM", appt.getFormattedTime());
        assertEquals("14:30", appt.getRawTimeString());
        assertTrue(appt.isUpcoming(today, now));

        appt.setStatus(Appointment.STATUS_COMPLETED);
        assertTrue(appt.isCompleted());
        assertFalse(appt.isUpcoming(today, now));

        appt.setStatus(Appointment.STATUS_CANCELLED);
        assertTrue(appt.isCancelled());
    }

    // -------------------------------------------------------------
    // Test 2: Add Upcoming Appointment (User A)
    // -------------------------------------------------------------
    @Test
    @Order(2)
    @DisplayName("Test 2: Add valid upcoming appointment for User A")
    public void testAddAppointmentUserA() {
        Appointment appt = new Appointment();
        appt.setUserId(userA.getUserId());
        appt.setDoctorName("Dr. Ramesh Sharma");
        appt.setSpecialization("Cardiologist");
        appt.setHospitalName("Apollo Hospital, Heart Center");
        appt.setAppointmentDate(Date.valueOf(today.plusDays(1))); // Tomorrow
        appt.setAppointmentTime(Time.valueOf("10:30:00"));
        appt.setReason("Routine hypertension and ECG review");
        appt.setNotes("Fasting blood test report needed");
        appt.setStatus(Appointment.STATUS_SCHEDULED);

        boolean added = appointmentDAO.addAppointment(appt);
        assertTrue(added, "Appointment should be inserted");
        apptA1_id = appt.getAppointmentId();
        assertTrue(apptA1_id > 0, "Generated appointment ID should be > 0");

        Appointment fetched = appointmentDAO.getAppointmentByIdAndUserId(apptA1_id, userA.getUserId());
        assertNotNull(fetched);
        assertEquals("Dr. Ramesh Sharma", fetched.getDoctorName());
        assertEquals("Cardiologist", fetched.getSpecialization());
        assertEquals("SCHEDULED", fetched.getStatus());
    }

    // -------------------------------------------------------------
    // Test 3: Add Second Upcoming Appointment (User A, Later Date)
    // -------------------------------------------------------------
    @Test
    @Order(3)
    @DisplayName("Test 3: Add second upcoming appointment for User A")
    public void testAddSecondAppointmentUserA() {
        Appointment appt = new Appointment();
        appt.setUserId(userA.getUserId());
        appt.setDoctorName("Dr. Sunita Patel");
        appt.setSpecialization("Dermatologist");
        appt.setHospitalName("Skin Care Clinic");
        appt.setAppointmentDate(Date.valueOf(today.plusDays(4))); // 4 days later
        appt.setAppointmentTime(Time.valueOf("15:00:00"));
        appt.setReason("Skin allergy consultation");
        appt.setStatus(Appointment.STATUS_SCHEDULED);

        boolean added = appointmentDAO.addAppointment(appt);
        assertTrue(added);
        apptA2_id = appt.getAppointmentId();
        assertTrue(apptA2_id > 0);
    }

    // -------------------------------------------------------------
    // Test 4: Add Appointment for User B & Test Data Isolation
    // -------------------------------------------------------------
    @Test
    @Order(4)
    @DisplayName("Test 4: User B appointment creation and cross-user data isolation")
    public void testUserBIsolation() {
        Appointment apptB = new Appointment();
        apptB.setUserId(userB.getUserId());
        apptB.setDoctorName("Dr. Anand Joshi");
        apptB.setSpecialization("Neurologist");
        apptB.setHospitalName("Metro Neuro Center");
        apptB.setAppointmentDate(Date.valueOf(today.plusDays(2)));
        apptB.setAppointmentTime(Time.valueOf("11:00:00"));
        apptB.setStatus(Appointment.STATUS_SCHEDULED);

        boolean added = appointmentDAO.addAppointment(apptB);
        assertTrue(added);
        apptB1_id = apptB.getAppointmentId();
        assertTrue(apptB1_id > 0);

        // User A must not be able to read User B's appointment
        Appointment crossFetch = appointmentDAO.getAppointmentByIdAndUserId(apptB1_id, userA.getUserId());
        assertNull(crossFetch, "User A must not be allowed to access User B's appointment");

        // User B must retrieve their own appointment
        Appointment ownFetch = appointmentDAO.getAppointmentByIdAndUserId(apptB1_id, userB.getUserId());
        assertNotNull(ownFetch);
        assertEquals("Dr. Anand Joshi", ownFetch.getDoctorName());
    }

    // -------------------------------------------------------------
    // Test 5: Upcoming Appointments Sorting (Ascending: Earliest First)
    // -------------------------------------------------------------
    @Test
    @Order(5)
    @DisplayName("Test 5: Upcoming appointments sorted by date/time ascending")
    public void testUpcomingSorting() {
        List<Appointment> upcomingA = appointmentDAO.getUpcomingAppointments(userA.getUserId(), today, now);
        assertEquals(2, upcomingA.size(), "User A should have 2 upcoming appointments");

        // Verify earliest appointment is first (Tomorrow before +4 days)
        Appointment first = upcomingA.get(0);
        Appointment second = upcomingA.get(1);

        assertEquals("Dr. Ramesh Sharma", first.getDoctorName());
        assertEquals("Dr. Sunita Patel", second.getDoctorName());
        assertTrue(first.getAppointmentDate().before(second.getAppointmentDate()));

        // Check nearest upcoming helper
        Appointment nearest = appointmentDAO.getNearestUpcomingAppointment(userA.getUserId(), today, now);
        assertNotNull(nearest);
        assertEquals(first.getAppointmentId(), nearest.getAppointmentId());
        assertEquals(2, appointmentDAO.getUpcomingAppointmentCount(userA.getUserId(), today, now));
    }

    // -------------------------------------------------------------
    // Test 6: Update Scheduled Appointment Details
    // -------------------------------------------------------------
    @Test
    @Order(6)
    @DisplayName("Test 6: Update scheduled appointment details")
    public void testUpdateAppointment() {
        Appointment appt = appointmentDAO.getAppointmentByIdAndUserId(apptA1_id, userA.getUserId());
        assertNotNull(appt);

        appt.setDoctorName("Dr. Ramesh K. Sharma (Senior Cardiologist)");
        appt.setAppointmentTime(Time.valueOf("11:00:00")); // Rescheduled by 30 mins
        appt.setReason("Hypertension review and updated blood pressure charting");

        boolean updated = appointmentDAO.updateAppointment(appt);
        assertTrue(updated, "Update should succeed");

        Appointment refreshed = appointmentDAO.getAppointmentByIdAndUserId(apptA1_id, userA.getUserId());
        assertEquals("Dr. Ramesh K. Sharma (Senior Cardiologist)", refreshed.getDoctorName());
        assertEquals("11:00 AM", refreshed.getFormattedTime());
    }

    // -------------------------------------------------------------
    // Test 7: Complete Appointment with Consultation Notes
    // -------------------------------------------------------------
    @Test
    @Order(7)
    @DisplayName("Test 7: Complete appointment and record consultation notes")
    public void testCompleteAppointment() {
        String consultationNotes = "BP: 120/80. Prescribed Telmisartan 40mg OD. Low sodium diet advised. Follow-up in 1 month.";
        boolean completed = appointmentDAO.completeAppointment(apptA1_id, userA.getUserId(), consultationNotes);
        assertTrue(completed, "Appointment should be marked completed");

        Appointment refreshed = appointmentDAO.getAppointmentByIdAndUserId(apptA1_id, userA.getUserId());
        assertNotNull(refreshed);
        assertTrue(refreshed.isCompleted());
        assertEquals(consultationNotes, refreshed.getNotes());

        // Upcoming count for User A should now be 1
        assertEquals(1, appointmentDAO.getUpcomingAppointmentCount(userA.getUserId(), today, now));

        // Completed appointment should now appear in History
        List<Appointment> history = appointmentDAO.getAppointmentHistory(userA.getUserId(), today, now);
        assertEquals(1, history.size());
        assertEquals(apptA1_id, history.get(0).getAppointmentId());
    }

    // -------------------------------------------------------------
    // Test 8: Update Consultation Notes on Completed Appointment
    // -------------------------------------------------------------
    @Test
    @Order(8)
    @DisplayName("Test 8: Update consultation notes on completed appointment")
    public void testUpdateConsultationNotes() {
        String updatedNotes = "BP: 120/80. Prescribed Telmisartan 40mg OD. Low sodium diet. Blood test scheduled for 15th.";
        boolean notesUpdated = appointmentDAO.updateConsultationNotes(apptA1_id, userA.getUserId(), updatedNotes);
        assertTrue(notesUpdated);

        Appointment refreshed = appointmentDAO.getAppointmentByIdAndUserId(apptA1_id, userA.getUserId());
        assertEquals(updatedNotes, refreshed.getNotes());
        assertTrue(refreshed.isCompleted());
    }

    // -------------------------------------------------------------
    // Test 9: Cancel Appointment (User A2)
    // -------------------------------------------------------------
    @Test
    @Order(9)
    @DisplayName("Test 9: Cancel appointment transitions status and retains in history")
    public void testCancelAppointment() {
        boolean cancelled = appointmentDAO.cancelAppointment(apptA2_id, userA.getUserId());
        assertTrue(cancelled);

        Appointment refreshed = appointmentDAO.getAppointmentByIdAndUserId(apptA2_id, userA.getUserId());
        assertNotNull(refreshed);
        assertTrue(refreshed.isCancelled());

        // User A upcoming count should now be 0
        assertEquals(0, appointmentDAO.getUpcomingAppointmentCount(userA.getUserId(), today, now));

        // Both completed and cancelled appear in history (total 2)
        List<Appointment> history = appointmentDAO.getAppointmentHistory(userA.getUserId(), today, now);
        assertEquals(2, history.size());
    }

    // -------------------------------------------------------------
    // Test 10: Security - Prevent Editing Cancelled Appointment
    // -------------------------------------------------------------
    @Test
    @Order(10)
    @DisplayName("Test 10: Cannot edit cancelled appointment as if scheduled")
    public void testCannotEditCancelled() {
        Appointment cancelled = appointmentDAO.getAppointmentByIdAndUserId(apptA2_id, userA.getUserId());
        cancelled.setDoctorName("Dr. Modified");

        // DAO updateAppointment restricts: WHERE status = 'SCHEDULED'
        boolean updateAttempt = appointmentDAO.updateAppointment(cancelled);
        assertFalse(updateAttempt, "Modifying a cancelled appointment should be rejected");
    }

    // -------------------------------------------------------------
    // Test 11: Security - Cross-User Update Prevention
    // -------------------------------------------------------------
    @Test
    @Order(11)
    @DisplayName("Test 11: User B cannot cancel or complete User A's appointment")
    public void testCrossUserSecurity() {
        // User B tries to cancel User A's appointment
        boolean crossCancel = appointmentDAO.cancelAppointment(apptA1_id, userB.getUserId());
        assertFalse(crossCancel, "User B must not cancel User A's appointment");

        // User B tries to complete User A's appointment
        boolean crossComplete = appointmentDAO.completeAppointment(apptA1_id, userB.getUserId(), "Hacked notes");
        assertFalse(crossComplete, "User B must not complete User A's appointment");
    }
}
