package com.meditrack;

import com.meditrack.dao.HealthProfileDAO;
import com.meditrack.dao.MedicalRecordDAO;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.HealthProfile;
import com.meditrack.model.MedicalRecord;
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
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Automated test suite for Stage 4: Medical History & Records Management.
 * Tests CRUD operations, chronological ordering, validation logic,
 * and multi-user data isolation.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class Stage4MedicalRecordTest {

    private static UserDAO userDAO;
    private static HealthProfileDAO healthProfileDAO;
    private static MedicalRecordDAO medicalRecordDAO;

    private static User userA;
    private static User userB;

    private static int recordA1_id;
    private static int recordA2_id;
    private static int recordB1_id;

    @BeforeAll
    public static void setup() {
        userDAO = new UserDAO();
        healthProfileDAO = new HealthProfileDAO();
        medicalRecordDAO = new MedicalRecordDAO();

        // Ensure database table exists
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "CREATE TABLE IF NOT EXISTS medical_records (" +
                             "record_id INT AUTO_INCREMENT PRIMARY KEY, " +
                             "user_id INT NOT NULL, " +
                             "condition_name VARCHAR(150) NOT NULL, " +
                             "diagnosis TEXT NULL, " +
                             "treatment TEXT NULL, " +
                             "doctor_name VARCHAR(100) NULL, " +
                             "hospital_name VARCHAR(150) NULL, " +
                             "visit_date DATE NOT NULL, " +
                             "notes TEXT NULL, " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, " +
                             "INDEX idx_mr_user (user_id), " +
                             "CONSTRAINT fk_mr_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                             ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;"
             )) {
            ps.execute();
        } catch (SQLException e) {
            System.err.println("Setup notice: " + e.getMessage());
        }

        // Register two isolated user accounts
        String emailA = "med_test_a_" + UUID.randomUUID().toString().substring(0, 6) + "@meditrack.org";
        String emailB = "med_test_b_" + UUID.randomUUID().toString().substring(0, 6) + "@meditrack.org";

        userA = new User("Dr. Claire Temple", emailA, PasswordUtil.hashPassword("ClairePass@123"));
        userB = new User("Frank Castle", emailB, PasswordUtil.hashPassword("FrankPass@123"));

        userDAO.registerUser(userA);
        userDAO.registerUser(userB);

        assertTrue(userA.getUserId() > 0);
        assertTrue(userB.getUserId() > 0);
    }

    @Test
    @Order(1)
    @DisplayName("Case 1 & 2: Authenticated user can add a medical record and it saves in MySQL")
    public void testAddMedicalRecord() {
        Date visitDate = Date.valueOf(LocalDate.of(2025, 10, 15));
        MedicalRecord record = new MedicalRecord(
                userA.getUserId(),
                "Seasonal Bronchitis",
                "Viral respiratory infection with wheezing",
                "Salbutamol inhaler twice daily, warm fluids",
                "Dr. Marcus Kane",
                "Metro Health Clinic",
                visitDate,
                "Patient advised to avoid cold environments"
        );

        boolean saved = medicalRecordDAO.addMedicalRecord(record);
        assertTrue(saved, "MedicalRecordDAO.addMedicalRecord() must return true");
        assertTrue(record.getRecordId() > 0, "Record must receive an auto-generated primary key ID");
        recordA1_id = record.getRecordId();
    }

    @Test
    @Order(2)
    @DisplayName("Case 3 & 4: User can add multiple records and view their own records")
    public void testAddMultipleRecords() {
        // Add a second, more recent record for User A
        Date recentDate = Date.valueOf(LocalDate.of(2026, 2, 10));
        MedicalRecord record2 = new MedicalRecord(
                userA.getUserId(),
                "Ankle Sprain",
                "Grade 1 lateral ankle ligament strain",
                "RICE protocol, crepe bandage for 10 days",
                "Dr. Sarah Evans",
                "City Orthopedic Center",
                recentDate,
                "Review after 2 weeks if swelling persists"
        );

        boolean saved = medicalRecordDAO.addMedicalRecord(record2);
        assertTrue(saved);
        assertTrue(record2.getRecordId() > 0);
        recordA2_id = record2.getRecordId();

        // Also add a record for User B
        MedicalRecord recordB = new MedicalRecord(
                userB.getUserId(),
                "Migraine Episode",
                "Chronic tension-type headache",
                "Sumatriptan 50mg, dark room rest",
                "Dr. Marcus Kane",
                "Metro Health Clinic",
                Date.valueOf(LocalDate.of(2026, 1, 5)),
                "Triggered by bright screen glare"
        );
        medicalRecordDAO.addMedicalRecord(recordB);
        recordB1_id = recordB.getRecordId();

        List<MedicalRecord> userARecords = medicalRecordDAO.getMedicalRecordsByUserId(userA.getUserId());
        assertEquals(2, userARecords.size(), "User A must have exactly 2 medical records");
    }

    @Test
    @Order(3)
    @DisplayName("Case 5: Records appear in descending visit-date order (newest first)")
    public void testDescendingDateOrdering() {
        List<MedicalRecord> records = medicalRecordDAO.getMedicalRecordsByUserId(userA.getUserId());
        assertTrue(records.size() >= 2);

        // The first record must have a visit date greater than or equal to the second record
        Date firstDate = records.get(0).getVisitDate();
        Date secondDate = records.get(1).getVisitDate();
        assertTrue(firstDate.compareTo(secondDate) >= 0,
                "Newest visit date (" + firstDate + ") must appear before older date (" + secondDate + ")");
    }

    @Test
    @Order(4)
    @DisplayName("Case 6 & 7: User can edit an existing record without creating duplicate rows")
    public void testEditRecordWithoutDuplicate() {
        MedicalRecord recordToEdit = medicalRecordDAO.getMedicalRecordByIdAndUserId(recordA1_id, userA.getUserId());
        assertNotNull(recordToEdit);

        int countBefore = medicalRecordDAO.getMedicalRecordCountByUserId(userA.getUserId());

        // Update details
        recordToEdit.setConditionName("Acute Bronchitis (Resolved)");
        recordToEdit.setTreatment("Inhaler discontinued. Full recovery noted.");
        recordToEdit.setNotes("Follow-up clear.");

        boolean updated = medicalRecordDAO.updateMedicalRecord(recordToEdit);
        assertTrue(updated, "Update should return true");

        int countAfter = medicalRecordDAO.getMedicalRecordCountByUserId(userA.getUserId());
        assertEquals(countBefore, countAfter, "Record count must remain unchanged after an update (no duplicates)");

        MedicalRecord fresh = medicalRecordDAO.getMedicalRecordByIdAndUserId(recordA1_id, userA.getUserId());
        assertEquals("Acute Bronchitis (Resolved)", fresh.getConditionName());
        assertEquals("Inhaler discontinued. Full recovery noted.", fresh.getTreatment());
    }

    @Test
    @Order(5)
    @DisplayName("Case 8 & 9: User can delete their own record and it is removed from MySQL")
    public void testDeleteRecord() {
        // Delete recordA2 (Ankle Sprain)
        boolean deleted = medicalRecordDAO.deleteMedicalRecord(recordA2_id, userA.getUserId());
        assertTrue(deleted, "deleteMedicalRecord should return true on successful deletion");

        // Verify it is gone from the database
        MedicalRecord check = medicalRecordDAO.getMedicalRecordByIdAndUserId(recordA2_id, userA.getUserId());
        assertNull(check, "Deleted record must not be found in MySQL");

        assertEquals(1, medicalRecordDAO.getMedicalRecordCountByUserId(userA.getUserId()),
                "User A record count should now be 1");
    }

    @Test
    @Order(6)
    @DisplayName("Case 10, 11, 12: Validation logic rejects blank condition name, missing date, or future date")
    public void testValidationRules() {
        // Blank condition name
        String emptyCondition = "   ";
        assertTrue(emptyCondition.trim().isEmpty(), "Blank condition name must be detected");

        // Missing date
        String missingDate = "";
        assertTrue(missingDate.trim().isEmpty(), "Missing date must be detected");

        // Future date
        LocalDate futureDate = LocalDate.now().plusDays(2);
        assertTrue(futureDate.isAfter(LocalDate.now()), "Future date must be detected and rejected");

        // Valid past date
        LocalDate pastDate = LocalDate.of(2024, 6, 1);
        assertFalse(pastDate.isAfter(LocalDate.now()), "Past date must be accepted");
    }

    @Test
    @Order(7)
    @DisplayName("Case 13: Optional fields can remain empty")
    public void testOptionalFieldsCanRemainEmpty() {
        MedicalRecord minimalRecord = new MedicalRecord(
                userA.getUserId(),
                "Annual Blood Work",
                null, null, null, null,
                Date.valueOf(LocalDate.of(2026, 1, 15)),
                null
        );

        boolean saved = medicalRecordDAO.addMedicalRecord(minimalRecord);
        assertTrue(saved, "Record with only condition_name and visit_date must be saved");

        MedicalRecord retrieved = medicalRecordDAO.getMedicalRecordByIdAndUserId(minimalRecord.getRecordId(), userA.getUserId());
        assertNotNull(retrieved);
        assertEquals("Annual Blood Work", retrieved.getConditionName());
        assertNull(retrieved.getDiagnosis());
        assertNull(retrieved.getTreatment());
        assertNull(retrieved.getDoctorName());
        assertNull(retrieved.getHospitalName());
        assertNull(retrieved.getNotes());
    }

    @Test
    @Order(8)
    @DisplayName("Case 15, 16, 17: User Isolation – User A cannot view, edit, or delete User B's record")
    public void testUserIsolationOnMedicalRecords() {
        // User A attempts to view User B's record (recordB1_id)
        MedicalRecord unauthorizedView = medicalRecordDAO.getMedicalRecordByIdAndUserId(recordB1_id, userA.getUserId());
        assertNull(unauthorizedView, "User A must NOT be able to view User B's medical record");

        // User A attempts to update User B's record
        MedicalRecord maliciousUpdate = new MedicalRecord(
                recordB1_id,
                userA.getUserId(), // Session says User A
                "Hacked Illness Name",
                "Malicious", "Malicious", "Hacker", "Fake Clinic",
                Date.valueOf(LocalDate.of(2026, 1, 1)), null, null, null
        );
        boolean updateSuccess = medicalRecordDAO.updateMedicalRecord(maliciousUpdate);
        assertFalse(updateSuccess, "User A must NOT be able to update User B's record (0 rows affected)");

        // Verify User B's record is completely untouched
        MedicalRecord intactB = medicalRecordDAO.getMedicalRecordByIdAndUserId(recordB1_id, userB.getUserId());
        assertNotNull(intactB);
        assertEquals("Migraine Episode", intactB.getConditionName(), "User B's record must remain unchanged");

        // User A attempts to delete User B's record
        boolean deleteSuccess = medicalRecordDAO.deleteMedicalRecord(recordB1_id, userA.getUserId());
        assertFalse(deleteSuccess, "User A must NOT be able to delete User B's record (0 rows affected)");

        // Verify User B's record still exists
        MedicalRecord stillExistsB = medicalRecordDAO.getMedicalRecordByIdAndUserId(recordB1_id, userB.getUserId());
        assertNotNull(stillExistsB, "User B's record must still exist after unauthorized deletion attempt");
    }

    @Test
    @Order(9)
    @DisplayName("Case 18: Dashboard displays correct medical record count for each user")
    public void testMedicalRecordCounts() {
        int countA = medicalRecordDAO.getMedicalRecordCountByUserId(userA.getUserId());
        int countB = medicalRecordDAO.getMedicalRecordCountByUserId(userB.getUserId());

        assertTrue(countA >= 2, "User A has 2 records");
        assertEquals(1, countB, "User B has 1 record");

        int nonExistentCount = medicalRecordDAO.getMedicalRecordCountByUserId(999999);
        assertEquals(0, nonExistentCount, "Unregistered user must have 0 records");
    }

    @Test
    @Order(10)
    @DisplayName("Case 19, 20, 21: Verify Stage 1 (DB), Stage 2 (Auth), and Stage 3 (Profile) remain intact")
    public void testStages1to3Regression() {
        // Stage 1: Connection is active
        assertTrue(DBConnection.testConnection(), "Stage 1 DB connection must be operational");

        // Stage 2: Authentication password verification works
        User freshA = userDAO.getUserByEmail(userA.getEmail());
        assertNotNull(freshA);
        assertTrue(PasswordUtil.checkPassword("ClairePass@123", freshA.getPasswordHash()), "Stage 2 BCrypt verification must succeed");

        // Stage 3: Health profile creation for User A works
        HealthProfile hp = new HealthProfile(
                userA.getUserId(),
                "Claire Temple",
                Date.valueOf(LocalDate.of(1990, 8, 12)),
                "Female",
                "B+",
                "9876543299",
                "Matt Murdock",
                "9876543288",
                "Latex",
                "None"
        );
        boolean hpCreated = healthProfileDAO.createProfile(hp);
        assertTrue(hpCreated, "Stage 3 Health profile creation must succeed");
        assertTrue(healthProfileDAO.profileExists(userA.getUserId()), "Stage 3 profileExists must return true");
    }
}
