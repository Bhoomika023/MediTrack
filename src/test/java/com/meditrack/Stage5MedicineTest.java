package com.meditrack;

import com.meditrack.dao.MedicationLogDAO;
import com.meditrack.dao.MedicineDAO;
import com.meditrack.dao.MedicineScheduleDAO;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.MedicationLog;
import com.meditrack.model.Medicine;
import com.meditrack.model.MedicineSchedule;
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
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Automated test suite for Stage 5: Medicine Management & Daily Medicine Reminders.
 * Tests CRUD operations, multi-time schedules, idempotent daily dose generation,
 * dose status tracking (PENDING, TAKEN, MISSED), adherence history, and multi-user data isolation.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class Stage5MedicineTest {

    private static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");

    private static UserDAO userDAO;
    private static MedicineDAO medicineDAO;
    private static MedicineScheduleDAO medicineScheduleDAO;
    private static MedicationLogDAO medicationLogDAO;

    private static User userA;
    private static User userB;

    private static int medA1_id;
    private static int medA2_id;
    private static int medB1_id;

    private static LocalDate today;

    @BeforeAll
    public static void setup() {
        userDAO = new UserDAO();
        medicineDAO = new MedicineDAO();
        medicineScheduleDAO = new MedicineScheduleDAO();
        medicationLogDAO = new MedicationLogDAO();
        today = LocalDate.now(INDIA_ZONE);

        // Ensure database tables exist
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps1 = conn.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS medicines (" +
                            "medicine_id INT AUTO_INCREMENT PRIMARY KEY, " +
                            "user_id INT NOT NULL, " +
                            "medicine_name VARCHAR(150) NOT NULL, " +
                            "dosage VARCHAR(100) NOT NULL, " +
                            "instructions TEXT NULL, " +
                            "start_date DATE NOT NULL, " +
                            "end_date DATE NULL, " +
                            "status ENUM('ACTIVE', 'COMPLETED', 'DISCONTINUED') NOT NULL DEFAULT 'ACTIVE', " +
                            "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                            "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, " +
                            "INDEX idx_med_user (user_id), " +
                            "CONSTRAINT fk_med_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;"
            )) {
                ps1.execute();
            }

            try (PreparedStatement ps2 = conn.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS medicine_schedules (" +
                            "schedule_id INT AUTO_INCREMENT PRIMARY KEY, " +
                            "medicine_id INT NOT NULL, " +
                            "scheduled_time TIME NOT NULL, " +
                            "is_active BOOLEAN NOT NULL DEFAULT TRUE, " +
                            "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                            "UNIQUE KEY uq_med_schedule (medicine_id, scheduled_time), " +
                            "INDEX idx_schedule_medicine (medicine_id), " +
                            "CONSTRAINT fk_schedule_medicine FOREIGN KEY (medicine_id) REFERENCES medicines(medicine_id) ON DELETE CASCADE" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;"
            )) {
                ps2.execute();
            }

            try (PreparedStatement ps3 = conn.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS medication_logs (" +
                            "log_id INT AUTO_INCREMENT PRIMARY KEY, " +
                            "schedule_id INT NOT NULL, " +
                            "log_date DATE NOT NULL, " +
                            "status ENUM('PENDING', 'TAKEN', 'MISSED') NOT NULL DEFAULT 'PENDING', " +
                            "marked_at TIMESTAMP NULL DEFAULT NULL, " +
                            "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                            "UNIQUE KEY uq_schedule_log_date (schedule_id, log_date), " +
                            "INDEX idx_log_schedule (schedule_id), " +
                            "INDEX idx_log_date (log_date), " +
                            "CONSTRAINT fk_log_schedule FOREIGN KEY (schedule_id) REFERENCES medicine_schedules(schedule_id) ON DELETE CASCADE" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;"
            )) {
                ps3.execute();
            }
        } catch (SQLException e) {
            System.err.println("Setup notice: " + e.getMessage());
        }

        // Create isolated test users
        String emailSuffixA = UUID.randomUUID().toString().substring(0, 8);
        String emailSuffixB = UUID.randomUUID().toString().substring(0, 8);

        userA = new User("Stage5 TestUser A", "user5a_" + emailSuffixA + "@testmeditrack.com",
                PasswordUtil.hashPassword("Password@123"));
        userB = new User("Stage5 TestUser B", "user5b_" + emailSuffixB + "@testmeditrack.com",
                PasswordUtil.hashPassword("Password@123"));

        userDAO.registerUser(userA);
        userDAO.registerUser(userB);

        userA = userDAO.getUserByEmail(userA.getEmail());
        userB = userDAO.getUserByEmail(userB.getEmail());
    }

    // -------------------------------------------------------------
    // Test 1: Model & Helper Logic
    // -------------------------------------------------------------
    @Test
    @Order(1)
    @DisplayName("Test 1: Medicine & Schedule models verify format and status helpers")
    public void testModelAndHelpers() {
        MedicineSchedule schedule = new MedicineSchedule(1, Time.valueOf("09:30:00"), true);
        assertEquals("09:30 AM", schedule.getFormattedTime());
        assertEquals("09:30", schedule.getRawTimeString());
        assertTrue(schedule.isActive());

        MedicationLog log = new MedicationLog(1, Date.valueOf(today), MedicationLog.STATUS_PENDING);
        log.setScheduledTime(Time.valueOf("20:00:00"));
        assertTrue(log.isPending());
        assertFalse(log.isTaken());
        assertFalse(log.isMissed());
        assertEquals("08:00 PM", log.getFormattedTime());

        Medicine med = new Medicine(1, "Metformin", "500 mg", "Take with breakfast",
                Date.valueOf(today), null, Medicine.STATUS_ACTIVE);
        assertTrue(med.isActive());
        assertFalse(med.isCompleted());
        assertFalse(med.isDiscontinued());
    }

    // -------------------------------------------------------------
    // Test 2: Add Medicine with Multi-Time Schedules (User A)
    // -------------------------------------------------------------
    @Test
    @Order(2)
    @DisplayName("Test 2: Add medicine with multiple daily schedules for User A")
    public void testAddMedicineWithMultiSchedules() {
        Medicine med = new Medicine();
        med.setUserId(userA.getUserId());
        med.setMedicineName("Amoxicillin");
        med.setDosage("500 mg (1 Capsule)");
        med.setInstructions("Take after food with plenty of water");
        med.setStartDate(Date.valueOf(today));
        med.setEndDate(Date.valueOf(today.plusDays(7)));
        med.setStatus(Medicine.STATUS_ACTIVE);

        List<String> times = Arrays.asList("08:00", "14:00", "20:00");
        boolean added = medicineDAO.addMedicineWithSchedules(med, times);
        assertTrue(added, "Medicine with schedules should be added successfully");
        medA1_id = med.getMedicineId();
        assertTrue(medA1_id > 0, "Medicine ID should be generated and > 0");

        // Verify retrieval
        Medicine fetched = medicineDAO.getMedicineByIdAndUserId(medA1_id, userA.getUserId());
        assertNotNull(fetched, "Medicine should be retrievable");
        assertEquals("Amoxicillin", fetched.getMedicineName());
        assertEquals(3, fetched.getSchedules().size(), "Should have 3 schedules");
    }

    // -------------------------------------------------------------
    // Test 3: Add Second Medicine for User A (Single Time)
    // -------------------------------------------------------------
    @Test
    @Order(3)
    @DisplayName("Test 3: Add second medicine with single schedule for User A")
    public void testAddSecondMedicine() {
        Medicine med = new Medicine();
        med.setUserId(userA.getUserId());
        med.setMedicineName("Atorvastatin");
        med.setDosage("10 mg (1 Tablet)");
        med.setInstructions("Take at bedtime");
        med.setStartDate(Date.valueOf(today));
        med.setEndDate(null); // Ongoing
        med.setStatus(Medicine.STATUS_ACTIVE);

        List<String> times = Arrays.asList("22:00");
        boolean added = medicineDAO.addMedicineWithSchedules(med, times);
        assertTrue(added);
        medA2_id = med.getMedicineId();
        assertTrue(medA2_id > 0);
        Medicine fetched = medicineDAO.getMedicineByIdAndUserId(medA2_id, userA.getUserId());
        assertNotNull(fetched);
        assertEquals(1, fetched.getSchedules().size());
    }

    // -------------------------------------------------------------
    // Test 4: Add Medicine for User B (Data Isolation)
    // -------------------------------------------------------------
    @Test
    @Order(4)
    @DisplayName("Test 4: Add medicine for User B and verify User A cannot access it")
    public void testUserBIsolation() {
        Medicine medB = new Medicine();
        medB.setUserId(userB.getUserId());
        medB.setMedicineName("Insulin Glargine");
        medB.setDosage("20 Units");
        medB.setInstructions("Subcutaneous injection once daily");
        medB.setStartDate(Date.valueOf(today));
        medB.setStatus(Medicine.STATUS_ACTIVE);

        List<String> times = Arrays.asList("21:00");
        boolean added = medicineDAO.addMedicineWithSchedules(medB, times);
        assertTrue(added);
        medB1_id = medB.getMedicineId();
        assertTrue(medB1_id > 0);

        // User A must not be able to retrieve User B's medicine
        Medicine crossFetch = medicineDAO.getMedicineByIdAndUserId(medB1_id, userA.getUserId());
        assertNull(crossFetch, "User A must not access User B's medicine");

        // User B must retrieve their own medicine
        Medicine ownFetch = medicineDAO.getMedicineByIdAndUserId(medB1_id, userB.getUserId());
        assertNotNull(ownFetch);
        assertEquals("Insulin Glargine", ownFetch.getMedicineName());
    }

    // -------------------------------------------------------------
    // Test 5: List Medicines by User
    // -------------------------------------------------------------
    @Test
    @Order(5)
    @DisplayName("Test 5: List medicines returns correct counts per user")
    public void testListMedicinesByUser() {
        List<Medicine> listA = medicineDAO.getMedicinesByUserId(userA.getUserId());
        assertEquals(2, listA.size(), "User A should have 2 medicines");

        List<Medicine> listB = medicineDAO.getMedicinesByUserId(userB.getUserId());
        assertEquals(1, listB.size(), "User B should have 1 medicine");

        assertEquals(2, medicineDAO.getActiveMedicineCountByUserId(userA.getUserId()));
        assertEquals(1, medicineDAO.getActiveMedicineCountByUserId(userB.getUserId()));
    }

    // -------------------------------------------------------------
    // Test 6: Update Medicine Details & Schedules
    // -------------------------------------------------------------
    @Test
    @Order(6)
    @DisplayName("Test 6: Update medicine details and change scheduled timings")
    public void testUpdateMedicine() {
        Medicine med = medicineDAO.getMedicineByIdAndUserId(medA1_id, userA.getUserId());
        assertNotNull(med);

        med.setDosage("625 mg (Enhanced Dose)");
        med.setInstructions("Take after meals with water - modified");

        // Change times from [08:00, 14:00, 20:00] to [09:00, 21:00]
        List<String> newTimes = Arrays.asList("09:00", "21:00");
        boolean updated = medicineDAO.updateMedicineWithSchedules(med, newTimes);
        assertTrue(updated, "Update should succeed");

        Medicine refreshed = medicineDAO.getMedicineByIdAndUserId(medA1_id, userA.getUserId());
        assertEquals("625 mg (Enhanced Dose)", refreshed.getDosage());

        // Check active schedules
        List<MedicineSchedule> activeSchedules = medicineScheduleDAO.getActiveSchedulesByMedicineId(medA1_id);
        assertEquals(2, activeSchedules.size(), "Should now have 2 active schedules");
    }

    // -------------------------------------------------------------
    // Test 7: Idempotent Daily Dose Generation
    // -------------------------------------------------------------
    @Test
    @Order(7)
    @DisplayName("Test 7: Idempotent daily dose generation creates correct pending entries")
    public void testDailyDoseGeneration() {
        // User A has medA1 (2 active schedules: 09:00, 21:00) and medA2 (1 schedule: 22:00) = 3 total doses today
        medicationLogDAO.generateTodayEntries(userA.getUserId(), today);

        // Check logs
        List<MedicationLog> todayLogs = medicationLogDAO.getTodayLogsByUserId(userA.getUserId(), today);
        assertEquals(3, todayLogs.size(), "Should have 3 dose entries for today");

        // Idempotency: Running again on the same day should insert 0 duplicates
        medicationLogDAO.generateTodayEntries(userA.getUserId(), today);
        List<MedicationLog> todayLogsAgain = medicationLogDAO.getTodayLogsByUserId(userA.getUserId(), today);
        assertEquals(3, todayLogsAgain.size(), "Idempotent rerun should not add duplicate entries");

        for (MedicationLog log : todayLogs) {
            assertTrue(log.isPending(), "Initial status must be PENDING");
            assertNotNull(log.getMedicineName());
            assertNotNull(log.getScheduledTime());
        }
    }

    // -------------------------------------------------------------
    // Test 8: Status Counts for User A
    // -------------------------------------------------------------
    @Test
    @Order(8)
    @DisplayName("Test 8: Daily status counts breakdown matches [3, 0, 3, 0]")
    public void testInitialStatusCounts() {
        int[] counts = medicationLogDAO.getTodayStatusCounts(userA.getUserId(), today);
        assertEquals(3, counts[0], "Total scheduled doses");
        assertEquals(0, counts[1], "Taken doses");
        assertEquals(3, counts[2], "Pending doses");
        assertEquals(0, counts[3], "Missed doses");
    }

    // -------------------------------------------------------------
    // Test 9: Mark Dose as Taken
    // -------------------------------------------------------------
    @Test
    @Order(9)
    @DisplayName("Test 9: Mark dose as Taken updates status and marked_at timestamp")
    public void testMarkDoseTaken() {
        List<MedicationLog> logs = medicationLogDAO.getTodayLogsByUserId(userA.getUserId(), today);
        MedicationLog firstLog = logs.get(0);

        boolean updated = medicationLogDAO.updateDoseStatus(firstLog.getLogId(), userA.getUserId(), MedicationLog.STATUS_TAKEN);
        assertTrue(updated, "Status update to TAKEN should succeed");

        MedicationLog refreshed = medicationLogDAO.getLogByIdAndUserId(firstLog.getLogId(), userA.getUserId());
        assertNotNull(refreshed);
        assertTrue(refreshed.isTaken());
        assertNotNull(refreshed.getMarkedAt(), "Marked timestamp must be populated");

        // Counts should now be: Total=3, Taken=1, Pending=2, Missed=0
        int[] counts = medicationLogDAO.getTodayStatusCounts(userA.getUserId(), today);
        assertEquals(3, counts[0]);
        assertEquals(1, counts[1]);
        assertEquals(2, counts[2]);
        assertEquals(0, counts[3]);
    }

    // -------------------------------------------------------------
    // Test 10: Mark Dose as Missed
    // -------------------------------------------------------------
    @Test
    @Order(10)
    @DisplayName("Test 10: Mark dose as Missed updates status correctly")
    public void testMarkDoseMissed() {
        List<MedicationLog> logs = medicationLogDAO.getTodayLogsByUserId(userA.getUserId(), today);
        MedicationLog secondLog = logs.get(1);

        boolean updated = medicationLogDAO.updateDoseStatus(secondLog.getLogId(), userA.getUserId(), MedicationLog.STATUS_MISSED);
        assertTrue(updated, "Status update to MISSED should succeed");

        MedicationLog refreshed = medicationLogDAO.getLogByIdAndUserId(secondLog.getLogId(), userA.getUserId());
        assertNotNull(refreshed);
        assertTrue(refreshed.isMissed());

        // Counts should now be: Total=3, Taken=1, Pending=1, Missed=1
        int[] counts = medicationLogDAO.getTodayStatusCounts(userA.getUserId(), today);
        assertEquals(3, counts[0]);
        assertEquals(1, counts[1]);
        assertEquals(1, counts[2]);
        assertEquals(1, counts[3]);
    }

    // -------------------------------------------------------------
    // Test 11: Cross-User Dose Protection
    // -------------------------------------------------------------
    @Test
    @Order(11)
    @DisplayName("Test 11: User B cannot modify or access User A's dose logs")
    public void testDoseSecurityIsolation() {
        List<MedicationLog> logsA = medicationLogDAO.getTodayLogsByUserId(userA.getUserId(), today);
        MedicationLog logA = logsA.get(0);

        // User B tries to update User A's dose
        boolean crossUpdate = medicationLogDAO.updateDoseStatus(logA.getLogId(), userB.getUserId(), MedicationLog.STATUS_MISSED);
        assertFalse(crossUpdate, "User B must not be able to modify User A's dose status");

        // User B tries to read User A's dose log directly
        MedicationLog crossFetch = medicationLogDAO.getLogByIdAndUserId(logA.getLogId(), userB.getUserId());
        assertNull(crossFetch, "User B must not access User A's dose log");
    }

    // -------------------------------------------------------------
    // Test 12: Medication Adherence History & Date Filter
    // -------------------------------------------------------------
    @Test
    @Order(12)
    @DisplayName("Test 12: Medication adherence history retrieval and date filter")
    public void testMedicationHistory() {
        List<MedicationLog> historyAll = medicationLogDAO.getMedicationHistoryByUserId(userA.getUserId(), null);
        assertEquals(3, historyAll.size());

        List<MedicationLog> historyToday = medicationLogDAO.getMedicationHistoryByUserId(userA.getUserId(), today);
        assertEquals(3, historyToday.size());

        List<MedicationLog> historyPast = medicationLogDAO.getMedicationHistoryByUserId(userA.getUserId(), today.minusDays(5));
        assertEquals(0, historyPast.size(), "Past date should return 0 entries");
    }

    // -------------------------------------------------------------
    // Test 13: Medicine Status Changes (Complete, Discontinue, Reactivate)
    // -------------------------------------------------------------
    @Test
    @Order(13)
    @DisplayName("Test 13: Medicine status transitions: Completed, Discontinued, Reactivate")
    public void testMedicineStatusTransitions() {
        // Complete medicine A2
        boolean completed = medicineDAO.updateMedicineStatus(medA2_id, userA.getUserId(), Medicine.STATUS_COMPLETED);
        assertTrue(completed);

        Medicine m2 = medicineDAO.getMedicineByIdAndUserId(medA2_id, userA.getUserId());
        assertTrue(m2.isCompleted());
        assertEquals(1, medicineDAO.getActiveMedicineCountByUserId(userA.getUserId()), "Only 1 active medicine should remain");

        // Discontinue medicine A1
        boolean discontinued = medicineDAO.updateMedicineStatus(medA1_id, userA.getUserId(), Medicine.STATUS_DISCONTINUED);
        assertTrue(discontinued);

        Medicine m1 = medicineDAO.getMedicineByIdAndUserId(medA1_id, userA.getUserId());
        assertTrue(m1.isDiscontinued());
        assertEquals(0, medicineDAO.getActiveMedicineCountByUserId(userA.getUserId()), "0 active medicines remaining");

        // Reactivate medicine A1
        boolean reactivated = medicineDAO.updateMedicineStatus(medA1_id, userA.getUserId(), Medicine.STATUS_ACTIVE);
        assertTrue(reactivated);

        Medicine m1Active = medicineDAO.getMedicineByIdAndUserId(medA1_id, userA.getUserId());
        assertTrue(m1Active.isActive());
        assertEquals(1, medicineDAO.getActiveMedicineCountByUserId(userA.getUserId()));
    }
}