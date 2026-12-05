package com.meditrack;

import com.meditrack.dao.AppointmentDAO;
import com.meditrack.dao.HealthAnalyticsDAO;
import com.meditrack.dao.HealthAnalyticsDAO.AdherenceStats;
import com.meditrack.dao.HealthProfileDAO;
import com.meditrack.dao.MedicalDocumentDAO;
import com.meditrack.dao.MedicalRecordDAO;
import com.meditrack.dao.MedicationLogDAO;
import com.meditrack.dao.MedicineDAO;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.Appointment;
import com.meditrack.model.HealthActivity;
import com.meditrack.model.HealthProfile;
import com.meditrack.model.MedicalDocument;
import com.meditrack.model.MedicalRecord;
import com.meditrack.model.MedicationLog;
import com.meditrack.model.Medicine;
import com.meditrack.model.User;
import com.meditrack.util.DBConnection;
import com.meditrack.util.PasswordUtil;
import org.junit.jupiter.api.AfterAll;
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
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Automated test suite for Stage 8: Health Analytics, Unified Dashboard & Report Generation.
 * Validates:
 * 1. Unified Dashboard stats aggregation (records, docs, medicines, appointments, reminders).
 * 2. Medication adherence calculation with date filtering and safe zero-data handling.
 * 3. Appointment and medicine status breakdowns.
 * 4. Recent chronological activity feed across modules.
 * 5. Full Personal Health Report data aggregation.
 * 6. Cross-user multi-tenant isolation across all analytics and report queries.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class Stage8HealthAnalyticsTest {

    private static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");

    private static UserDAO userDAO;
    private static HealthProfileDAO healthProfileDAO;
    private static MedicalRecordDAO medicalRecordDAO;
    private static MedicalDocumentDAO medicalDocumentDAO;
    private static MedicineDAO medicineDAO;
    private static MedicationLogDAO medicationLogDAO;
    private static AppointmentDAO appointmentDAO;
    private static HealthAnalyticsDAO healthAnalyticsDAO;

    private static User userA;
    private static User userB;

    private static LocalDate today;
    private static LocalTime now;

    @BeforeAll
    public static void setup() {
        userDAO = new UserDAO();
        healthProfileDAO = new HealthProfileDAO();
        medicalRecordDAO = new MedicalRecordDAO();
        medicalDocumentDAO = new MedicalDocumentDAO();
        medicineDAO = new MedicineDAO();
        medicationLogDAO = new MedicationLogDAO();
        appointmentDAO = new AppointmentDAO();
        healthAnalyticsDAO = new HealthAnalyticsDAO();

        today = LocalDate.now(INDIA_ZONE);
        now = LocalTime.now(INDIA_ZONE);

        // Create User A
        String emailA = "analytics_user_a_" + UUID.randomUUID().toString().substring(0, 8) + "@meditrack.com";
        userA = new User("Alice Analytics", emailA, PasswordUtil.hashPassword("Password@123"));
        userDAO.registerUser(userA);
        userA = userDAO.getUserByEmail(emailA);
        assertNotNull(userA);

        // Create User B
        String emailB = "analytics_user_b_" + UUID.randomUUID().toString().substring(0, 8) + "@meditrack.com";
        userB = new User("Bob Analytics", emailB, PasswordUtil.hashPassword("Password@123"));
        userDAO.registerUser(userB);
        userB = userDAO.getUserByEmail(emailB);
        assertNotNull(userB);

        // Seed User A Data across all modules:
        // 1. Health Profile
        HealthProfile profileA = new HealthProfile(
                userA.getUserId(),
                "Alice Walker",
                Date.valueOf(LocalDate.of(1992, 4, 15)),
                "Female",
                "O+",
                "9876543210",
                "David Walker",
                "9876543211",
                "Penicillin",
                "Mild Asthma"
        );
        healthProfileDAO.createProfile(profileA);

        // 2. Medical Record
        MedicalRecord recA = new MedicalRecord(
                userA.getUserId(),
                "Asthma Consultation",
                "Bronchial hypersensitivity",
                "Inhaler Budecort 200mcg",
                "Dr. Rajiv Sen",
                "Metro Chest Clinic",
                Date.valueOf(today.minusDays(10)),
                "Review after 1 month"
        );
        medicalRecordDAO.addMedicalRecord(recA);

        // 3. Medical Document
        MedicalDocument docA = new MedicalDocument(
                userA.getUserId(),
                null,
                "spirometry_test.pdf",
                "spiro_" + UUID.randomUUID() + ".pdf",
                "Lab Report",
                "application/pdf",
                204800L,
                "Pulmonary lung capacity test"
        );
        medicalDocumentDAO.addDocument(docA);

        // 4. Medicine with daily schedule
        Medicine medA = new Medicine(
                userA.getUserId(),
                "Budecort Inhaler",
                "200 mcg",
                "2 puffs twice daily",
                Date.valueOf(today.minusDays(15)),
                Date.valueOf(today.plusDays(15)),
                Medicine.STATUS_ACTIVE
        );
        medicineDAO.addMedicineWithSchedules(medA, Arrays.asList("08:00", "20:00"));

        // Generate today's logs for User A
        medicationLogDAO.generateTodayEntries(userA.getUserId(), today);
        List<MedicationLog> todayLogs = medicationLogDAO.getTodayLogsByUserId(userA.getUserId(), today);
        if (!todayLogs.isEmpty()) {
            // Mark first dose as TAKEN
            medicationLogDAO.updateDoseStatus(todayLogs.get(0).getLogId(), userA.getUserId(), MedicationLog.STATUS_TAKEN);
        }

        // 5. Appointments for User A (1 scheduled upcoming, 1 completed in past)
        Appointment apptUpcoming = new Appointment(
                userA.getUserId(),
                "Dr. Sarah Jenkins",
                "Pulmonology",
                "Apollo Hospital",
                Date.valueOf(today.plusDays(3)),
                Time.valueOf("10:30:00"),
                "Follow-up checkup",
                null,
                Appointment.STATUS_SCHEDULED
        );
        appointmentDAO.addAppointment(apptUpcoming);

        Appointment apptPast = new Appointment(
                userA.getUserId(),
                "Dr. Rajiv Sen",
                "General Medicine",
                "Metro Clinic",
                Date.valueOf(today.minusDays(10)),
                Time.valueOf("11:00:00"),
                "Initial wheezing evaluation",
                "Advised spirometry test and inhaler",
                Appointment.STATUS_COMPLETED
        );
        appointmentDAO.addAppointment(apptPast);
    }

    @AfterAll
    public static void teardown() {
        try (Connection conn = DBConnection.getConnection()) {
            if (userA != null) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
                    ps.setInt(1, userA.getUserId());
                    ps.executeUpdate();
                }
            }
            if (userB != null) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
                    ps.setInt(1, userB.getUserId());
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            System.err.println("Teardown error: " + e.getMessage());
        }
    }

    @Test
    @Order(1)
    @DisplayName("Test 1: Unified Dashboard Metrics Aggregation for User A")
    public void testDashboardMetricsAggregation() {
        // Health Profile status
        HealthProfile p = healthProfileDAO.getProfileByUserId(userA.getUserId());
        assertNotNull(p);
        assertEquals("O+", p.getBloodGroup());

        // Medical Record count
        int recCount = medicalRecordDAO.getMedicalRecordCountByUserId(userA.getUserId());
        assertEquals(1, recCount);

        // Uploaded Document count
        int docCount = medicalDocumentDAO.getDocumentCountByUserId(userA.getUserId());
        assertEquals(1, docCount);

        // Active Medicine count
        int medCount = medicineDAO.getActiveMedicineCountByUserId(userA.getUserId());
        assertEquals(1, medCount);

        // Upcoming Appointments count and nearest
        int upcomingCount = appointmentDAO.getUpcomingAppointmentCount(userA.getUserId(), today, now);
        assertEquals(1, upcomingCount);

        Appointment nearest = appointmentDAO.getNearestUpcomingAppointment(userA.getUserId(), today, now);
        assertNotNull(nearest);
        assertEquals("Dr. Sarah Jenkins", nearest.getDoctorName());

        // Top 3 upcoming appointments
        List<Appointment> upcomingList = appointmentDAO.getUpcomingAppointments(userA.getUserId(), today, now);
        assertEquals(1, upcomingList.size());

        // Today's Reminder counts
        int[] reminderCounts = medicationLogDAO.getTodayStatusCounts(userA.getUserId(), today);
        assertEquals(2, reminderCounts[0], "Total scheduled doses should be 2");
        assertEquals(1, reminderCounts[1], "Taken doses should be 1");
        assertEquals(1, reminderCounts[2], "Pending doses should be 1");
        assertEquals(0, reminderCounts[3], "Missed doses should be 0");
    }

    @Test
    @Order(2)
    @DisplayName("Test 2: Medication Adherence Calculation Formula")
    public void testMedicationAdherenceCalculation() {
        // User A has 1 Taken, 0 Missed, 1 Pending
        AdherenceStats stats = healthAnalyticsDAO.getMedicationAdherenceStats(userA.getUserId(), null, null);
        assertNotNull(stats);
        assertEquals(1, stats.getTaken());
        assertEquals(0, stats.getMissed());
        assertEquals(1, stats.getPending());
        assertEquals(2, stats.getTotal());

        // Formula: (Taken / (Taken + Missed)) * 100 -> (1 / (1 + 0)) * 100 = 100.0%
        assertTrue(stats.hasData());
        assertEquals(100.0, stats.getAdherenceRate(), 0.01);
        assertEquals("100.0%", stats.getFormattedRate());
    }

    @Test
    @Order(3)
    @DisplayName("Test 3: Adherence Zero-Data Handling (Not enough data yet)")
    public void testAdherenceZeroDataHandling() {
        // User B has no medication logs at all
        AdherenceStats emptyStats = healthAnalyticsDAO.getMedicationAdherenceStats(userB.getUserId(), null, null);
        assertNotNull(emptyStats);
        assertEquals(0, emptyStats.getTaken());
        assertEquals(0, emptyStats.getMissed());
        assertEquals(0, emptyStats.getPending());
        assertEquals(0, emptyStats.getTotal());
        assertFalse(emptyStats.hasData());
        assertEquals(-1.0, emptyStats.getAdherenceRate());
        assertEquals("Not enough data yet", emptyStats.getFormattedRate());
    }

    @Test
    @Order(4)
    @DisplayName("Test 4: Medicine Usage Breakdown Statistics")
    public void testMedicineUsageBreakdown() {
        Map<String, Integer> breakdown = healthAnalyticsDAO.getMedicineUsageBreakdown(userA.getUserId());
        assertNotNull(breakdown);
        assertEquals(1, breakdown.get("ACTIVE"));
        assertEquals(0, breakdown.get("COMPLETED"));
        assertEquals(0, breakdown.get("DISCONTINUED"));
        assertEquals(1, breakdown.get("TOTAL"));

        // User B has 0 medicines
        Map<String, Integer> bBreakdown = healthAnalyticsDAO.getMedicineUsageBreakdown(userB.getUserId());
        assertEquals(0, bBreakdown.get("TOTAL"));
    }

    @Test
    @Order(5)
    @DisplayName("Test 5: Appointment Status Distribution Statistics")
    public void testAppointmentStatusDistribution() {
        Map<String, Integer> apptStats = healthAnalyticsDAO.getAppointmentStats(userA.getUserId());
        assertNotNull(apptStats);
        assertEquals(1, apptStats.get("SCHEDULED"));
        assertEquals(1, apptStats.get("COMPLETED"));
        assertEquals(0, apptStats.get("CANCELLED"));
        assertEquals(2, apptStats.get("TOTAL"));

        // All appointments query (newest first)
        List<Appointment> allAppts = appointmentDAO.getAllAppointmentsByUserId(userA.getUserId());
        assertEquals(2, allAppts.size());
        assertTrue(allAppts.get(0).getAppointmentDate().compareTo(allAppts.get(1).getAppointmentDate()) >= 0);
    }

    @Test
    @Order(6)
    @DisplayName("Test 6: Medical Records & Documents Overview Statistics")
    public void testRecordsAndDocumentsOverview() {
        Map<String, Object> overview = healthAnalyticsDAO.getMedicalRecordsAndDocumentsOverview(userA.getUserId());
        assertNotNull(overview);
        assertEquals(1, overview.get("recordCount"));
        assertEquals(1, overview.get("documentCount"));
        assertNotNull(overview.get("mostRecentRecordDate"));
        assertNotNull(overview.get("mostRecentDocDate"));
    }

    @Test
    @Order(7)
    @DisplayName("Test 7: Recent Chronological Health Activity Feed")
    public void testRecentActivitiesFeed() {
        List<HealthActivity> activities = healthAnalyticsDAO.getRecentActivities(userA.getUserId(), 5);
        assertNotNull(activities);
        assertFalse(activities.isEmpty());
        assertTrue(activities.size() <= 5);

        // Verify elements have non-null types and formatted dates
        for (HealthActivity act : activities) {
            assertNotNull(act.getType());
            assertNotNull(act.getTitle());
            assertNotNull(act.getDescription());
            assertNotNull(act.getFormattedDate());
            assertNotNull(act.getIcon());
            assertNotNull(act.getBadgeClass());
        }
    }

    @Test
    @Order(8)
    @DisplayName("Test 8: Cross-User Multi-Tenant Security Isolation on Analytics and Reports")
    public void testCrossUserSecurityIsolation() {
        // User B queries adherence -> should NOT see User A's logs
        AdherenceStats bStats = healthAnalyticsDAO.getMedicationAdherenceStats(userB.getUserId(), null, null);
        assertEquals(0, bStats.getTaken());
        assertEquals(0, bStats.getTotal());

        // User B queries activities -> should NOT see User A's activities
        List<HealthActivity> bActivities = healthAnalyticsDAO.getRecentActivities(userB.getUserId(), 5);
        assertTrue(bActivities.isEmpty(), "User B must have no activities");

        // User B queries appointment stats -> should be 0
        Map<String, Integer> bAppts = healthAnalyticsDAO.getAppointmentStats(userB.getUserId());
        assertEquals(0, bAppts.get("TOTAL"));

        // User B queries records overview -> should be 0
        Map<String, Object> bOverview = healthAnalyticsDAO.getMedicalRecordsAndDocumentsOverview(userB.getUserId());
        assertEquals(0, bOverview.get("recordCount"));
        assertEquals(0, bOverview.get("documentCount"));
    }
}
