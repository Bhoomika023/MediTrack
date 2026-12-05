package com.meditrack.util;

import com.meditrack.dao.MedicationLogDAO;
import com.meditrack.dao.MedicineDAO;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.MedicationLog;
import com.meditrack.model.Medicine;
import com.meditrack.model.User;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Diagnostic test investigating MySQL Connector/J timezone handling,
 * specifically DATE and TIMESTAMP behaviors at the Indian midnight boundary (IST = UTC+05:30).
 */
public class TimezoneBoundaryTest {

    private static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");
    private static User testUser;
    private static Medicine testMedicine;
    private static int scheduleId;

    private static UserDAO userDAO;
    private static MedicineDAO medicineDAO;
    private static MedicationLogDAO medicationLogDAO;

    @BeforeAll
    public static void setUp() throws SQLException {
        userDAO = new UserDAO();
        medicineDAO = new MedicineDAO();
        medicationLogDAO = new MedicationLogDAO();

        // Create a dedicated test user
        String email = "tz_test_" + UUID.randomUUID().toString().substring(0, 8) + "@meditrack.org";
        testUser = new User("Timezone Test User", email, PasswordUtil.hashPassword("Password123!"));
        userDAO.registerUser(testUser);
        assertTrue(testUser.getUserId() > 0, "Test user registered");

        // Create an active medicine spanning from 2026-11-01 to 2026-12-31
        Date startDate = Date.valueOf(LocalDate.of(2026, 11, 1));
        Date endDate = Date.valueOf(LocalDate.of(2026, 12, 31));
        testMedicine = new Medicine(testUser.getUserId(), "TimezoneTestMed", "10mg", "Once daily", startDate, endDate, Medicine.STATUS_ACTIVE);
        boolean medAdded = medicineDAO.addMedicineWithSchedules(testMedicine, Collections.singletonList("08:00"));
        assertTrue(medAdded, "Medicine with schedule added");

        // Retrieve the generated schedule_id
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT schedule_id FROM medicine_schedules WHERE medicine_id = ?")) {
            ps.setInt(1, testMedicine.getMedicineId());
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next(), "Schedule exists");
                scheduleId = rs.getInt("schedule_id");
            }
        }
    }

    @AfterAll
    public static void tearDown() throws SQLException {
        // Clean up test user (cascades to medicines, schedules, logs)
        if (testUser != null && testUser.getUserId() > 0) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
                ps.setInt(1, testUser.getUserId());
                ps.executeUpdate();
            }
        }
    }

    @Test
    @DisplayName("Verify DATE binding and retrieval behavior directly through JDBC")
    public void testDirectSqlDateBindingAndRetrieval() throws SQLException {
        // Test date: 2026-11-29
        LocalDate localDate = LocalDate.of(2026, 11, 29);
        Date sqlDate = Date.valueOf(localDate);

        try (Connection conn = DBConnection.getConnection()) {
            // Verify what SQL query returns when passing Date.valueOf(localDate)
            try (PreparedStatement ps = conn.prepareStatement("SELECT ? AS bound_date, CAST(? AS CHAR) AS str_date")) {
                ps.setDate(1, sqlDate);
                ps.setDate(2, sqlDate);
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    Date retrievedDate = rs.getDate("bound_date");
                    String strDate = rs.getString("str_date");

                    System.out.println("=== Direct JDBC DATE Check ===");
                    System.out.println("Input LocalDate: " + localDate);
                    System.out.println("Retrieved java.sql.Date: " + retrievedDate);
                    System.out.println("MySQL CAST(? AS CHAR): " + strDate);

                    assertEquals("2026-11-29", strDate, "MySQL must see 2026-11-29 as string");
                    assertEquals(localDate, retrievedDate.toLocalDate(), "Retrieved date must match input LocalDate");
                }
            }
        }
    }

    @Test
    @DisplayName("Verify medication log generation and retrieval across 4 Indian midnight boundary times")
    public void testMidnightBoundaryTimes() throws SQLException {
        // We will test 4 simulated target times for date 2026-11-30 in Asia/Kolkata:
        // 1. 00:15 IST (UTC: 2026-11-29 18:45)
        // 2. 04:59 IST (UTC: 2026-11-29 23:29)
        // 3. 05:30 IST (UTC: 2026-11-30 00:00)
        // 4. 06:00 IST (UTC: 2026-11-30 00:30)

        String[] testTimes = {"00:15", "04:59", "05:30", "06:00"};
        LocalDate targetDate = LocalDate.of(2026, 11, 30);

        for (String timeStr : testTimes) {
            LocalTime localTime = LocalTime.parse(timeStr);
            ZonedDateTime zdt = ZonedDateTime.of(targetDate, localTime, INDIA_ZONE);
            LocalDate istDate = zdt.toLocalDate();
            LocalDateTime istDateTime = zdt.toLocalDateTime();

            System.out.println("\n--- Testing Boundary Time: " + timeStr + " IST ---");
            System.out.println("ZonedDateTime (IST): " + zdt);
            System.out.println("Instant (UTC): " + zdt.toInstant());
            System.out.println("Evaluated Calendar Date in IST: " + istDate);

            assertEquals(targetDate, istDate, "Calendar date in IST must be 2026-11-30");

            // 1. Generate entries for this date
            medicationLogDAO.generateTodayEntries(testUser.getUserId(), istDate);

            // 2. Query raw database row directly using SQL to check exact value stored in MySQL column
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "SELECT log_id, schedule_id, log_date, CAST(log_date AS CHAR) as raw_date, status, marked_at " +
                         "FROM medication_logs WHERE schedule_id = ? AND log_date = ?")) {
                ps.setInt(1, scheduleId);
                ps.setDate(2, Date.valueOf(istDate));
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next(), "A medication log row must exist for schedule and date");
                    int logId = rs.getInt("log_id");
                    String rawDate = rs.getString("raw_date");
                    Date dbDate = rs.getDate("log_date");

                    System.out.println("Database stored raw log_date: " + rawDate);
                    System.out.println("Database rs.getDate(log_date): " + dbDate);

                    assertEquals("2026-11-30", rawDate, "Raw MySQL DATE must be 2026-11-30 for time " + timeStr);
                    assertEquals(targetDate, dbDate.toLocalDate(), "Retrieved LocalDate must be 2026-11-30");

                    // 3. Test updating dose status with simulated markedAt timestamp
                    boolean updated = medicationLogDAO.updateDoseStatus(logId, testUser.getUserId(), MedicationLog.STATUS_TAKEN, istDateTime);
                    assertTrue(updated, "Dose status updated to TAKEN");

                    // Verify retrieved status and marked_at via DAO
                    List<MedicationLog> logs = medicationLogDAO.getTodayLogsByUserId(testUser.getUserId(), istDate);
                    assertFalse(logs.isEmpty(), "Logs list not empty");
                    MedicationLog log = logs.get(0);
                    assertEquals(MedicationLog.STATUS_TAKEN, log.getStatus());
                    assertNotNull(log.getMarkedAt(), "marked_at must be populated");
                    System.out.println("Retrieved log marked_at timestamp: " + log.getMarkedAt());
                }
            }
        }
    }
}
