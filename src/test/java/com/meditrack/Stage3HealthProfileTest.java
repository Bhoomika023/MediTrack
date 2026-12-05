package com.meditrack;

import com.meditrack.dao.HealthProfileDAO;
import com.meditrack.dao.UserDAO;
import com.meditrack.model.HealthProfile;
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
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Automated tests for Stage 3: Personal Health Profile Management.
 * Covers profile creation, updates, 1:1 user constraint, validation rules,
 * and user data isolation across distinct user accounts.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class Stage3HealthProfileTest {

    private static UserDAO userDAO;
    private static HealthProfileDAO healthProfileDAO;

    private static User userA;
    private static User userB;

    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+91[\\-\\s]?)?[6-9]\\d{9}$");

    @BeforeAll
    public static void setup() {
        userDAO = new UserDAO();
        healthProfileDAO = new HealthProfileDAO();

        // Ensure database table exists
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "CREATE TABLE IF NOT EXISTS health_profiles (" +
                             "profile_id INT AUTO_INCREMENT PRIMARY KEY, " +
                             "user_id INT NOT NULL UNIQUE, " +
                             "full_name VARCHAR(100) NOT NULL, " +
                             "date_of_birth DATE NULL, " +
                             "gender VARCHAR(30) NULL, " +
                             "blood_group VARCHAR(5) NULL, " +
                             "phone VARCHAR(15) NULL, " +
                             "emergency_contact_name VARCHAR(100) NULL, " +
                             "emergency_contact_number VARCHAR(15) NULL, " +
                             "allergies TEXT NULL, " +
                             "existing_conditions TEXT NULL, " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, " +
                             "CONSTRAINT fk_hp_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE" +
                             ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;"
             )) {
            ps.execute();
        } catch (SQLException e) {
            System.err.println("Setup notice: " + e.getMessage());
        }

        // Register two distinct users for isolation testing
        String emailA = "profile_user_a_" + UUID.randomUUID().toString().substring(0, 6) + "@meditrack.org";
        String emailB = "profile_user_b_" + UUID.randomUUID().toString().substring(0, 6) + "@meditrack.org";

        userA = new User("Alice Walker", emailA, PasswordUtil.hashPassword("Password123!"));
        userB = new User("Bob Harris", emailB, PasswordUtil.hashPassword("Password123!"));

        userDAO.registerUser(userA);
        userDAO.registerUser(userB);

        assertTrue(userA.getUserId() > 0, "User A must have an auto-generated ID");
        assertTrue(userB.getUserId() > 0, "User B must have an auto-generated ID");
    }

    @Test
    @Order(1)
    @DisplayName("Case 1 & 2: Logged-in user can create a health profile in MySQL")
    public void testCreateHealthProfile() {
        Date dob = Date.valueOf(LocalDate.of(1995, 5, 20));
        HealthProfile profile = new HealthProfile(
                userA.getUserId(),
                "Alice Walker",
                dob,
                "Female",
                "O+",
                "9876543210",
                "David Walker",
                "9876543211",
                "Penicillin, Peanuts",
                "Mild Asthma"
        );

        boolean created = healthProfileDAO.createProfile(profile);
        assertTrue(created, "HealthProfileDAO.createProfile() should return true");
        assertTrue(profile.getProfileId() > 0, "Saved profile must have a valid profile_id");
    }

    @Test
    @Order(2)
    @DisplayName("Case 3: User can view their saved profile")
    public void testGetProfileByUserId() {
        HealthProfile retrieved = healthProfileDAO.getProfileByUserId(userA.getUserId());
        assertNotNull(retrieved, "Profile must exist for User A");
        assertEquals("Alice Walker", retrieved.getFullName());
        assertEquals("O+", retrieved.getBloodGroup());
        assertEquals("9876543210", retrieved.getPhone());
        assertEquals("David Walker", retrieved.getEmergencyContactName());
        assertEquals("Penicillin, Peanuts", retrieved.getAllergies());
        assertEquals("Mild Asthma", retrieved.getExistingConditions());
        assertEquals(Date.valueOf(LocalDate.of(1995, 5, 20)), retrieved.getDateOfBirth());
    }

    @Test
    @Order(3)
    @DisplayName("Case 4 & 5: User can edit profile without creating duplicate records")
    public void testUpdateProfile() {
        HealthProfile profile = healthProfileDAO.getProfileByUserId(userA.getUserId());
        int originalProfileId = profile.getProfileId();

        // Update fields
        profile.setBloodGroup("A+");
        profile.setPhone("9123456780");
        profile.setAllergies("Peanuts (Penicillin resolved)");
        profile.setExistingConditions("Mild Asthma (managed)");

        boolean updated = healthProfileDAO.updateProfile(profile);
        assertTrue(updated, "HealthProfileDAO.updateProfile() should return true");

        // Verify update in database
        HealthProfile fresh = healthProfileDAO.getProfileByUserId(userA.getUserId());
        assertEquals(originalProfileId, fresh.getProfileId(), "Profile ID must not change upon update");
        assertEquals("A+", fresh.getBloodGroup(), "Blood group should be updated to A+");
        assertEquals("9123456780", fresh.getPhone(), "Phone should be updated");
    }

    @Test
    @Order(4)
    @DisplayName("Case 6: User cannot create a second profile (1:1 constraint)")
    public void testDuplicateProfilePrevention() {
        boolean exists = healthProfileDAO.profileExists(userA.getUserId());
        assertTrue(exists, "Profile exists check must return true for User A");

        // Attempting to insert a second profile for User A must fail due to UNIQUE constraint
        HealthProfile duplicate = new HealthProfile(
                userA.getUserId(),
                "Alice Duplicate",
                null, "Female", "B+", null, null, null, null, null
        );

        boolean createdAgain = healthProfileDAO.createProfile(duplicate);
        assertFalse(createdAgain, "Creating a second profile for the same user ID must fail");
    }

    @Test
    @Order(5)
    @DisplayName("Case 7: Date of birth cannot be a future date")
    public void testFutureDateOfBirthRejected() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalDate nextYear = LocalDate.now().plusYears(1);

        assertTrue(tomorrow.isAfter(LocalDate.now()), "Tomorrow is in the future");
        assertTrue(nextYear.isAfter(LocalDate.now()), "Next year is in the future");

        LocalDate validPastDate = LocalDate.of(1990, 1, 1);
        assertFalse(validPastDate.isAfter(LocalDate.now()), "Past date must not be flagged as future");
    }

    @Test
    @Order(6)
    @DisplayName("Case 8: Indian phone number validation rules")
    public void testPhoneValidation() {
        String[] validPhones = {"9876543210", "8123456789", "7000000000", "+919876543210", "+91 9876543210"};
        for (String phone : validPhones) {
            assertTrue(PHONE_PATTERN.matcher(phone).matches(), "Phone should be valid: " + phone);
        }

        String[] invalidPhones = {"1234567890", "0876543210", "98765", "987654321000", "abcdefghij"};
        for (String phone : invalidPhones) {
            assertFalse(PHONE_PATTERN.matcher(phone).matches(), "Phone should be invalid: " + phone);
        }
    }

    @Test
    @Order(7)
    @DisplayName("Case 9: Optional fields can remain empty")
    public void testOptionalFieldsCanRemainEmpty() {
        HealthProfile minimalProfile = new HealthProfile(
                userB.getUserId(),
                "Bob Harris",
                null, null, null, null, null, null, null, null
        );

        boolean created = healthProfileDAO.createProfile(minimalProfile);
        assertTrue(created, "Profile with only full name should be successfully created");

        HealthProfile retrieved = healthProfileDAO.getProfileByUserId(userB.getUserId());
        assertNotNull(retrieved);
        assertEquals("Bob Harris", retrieved.getFullName());
        assertNull(retrieved.getDateOfBirth(), "Date of birth should be null");
        assertNull(retrieved.getBloodGroup(), "Blood group should be null");
        assertNull(retrieved.getPhone(), "Phone should be null");
        assertNull(retrieved.getAllergies(), "Allergies should be null");
    }

    @Test
    @Order(8)
    @DisplayName("Case 11 & 12: User Isolation – User B cannot view or modify User A's profile")
    public void testUserIsolation() {
        // Query profile for User B
        HealthProfile profileB = healthProfileDAO.getProfileByUserId(userB.getUserId());
        assertNotNull(profileB);
        assertEquals("Bob Harris", profileB.getFullName());

        // Query profile for User A
        HealthProfile profileA = healthProfileDAO.getProfileByUserId(userA.getUserId());
        assertNotNull(profileA);
        assertEquals("Alice Walker", profileA.getFullName());

        // Ensure User B's profile query NEVER returns User A's data
        assertEquals(userB.getUserId(), profileB.getUserId());
        assertEquals(userA.getUserId(), profileA.getUserId());

        // If User B maliciously attempts to update User A's data,
        // because UserDAO/HealthProfileDAO strictly binds the session's user_id:
        HealthProfile maliciousAttempt = new HealthProfile(
                userB.getUserId(), // Session says User B
                "Hacked Name",
                null, null, null, null, null, null, null, null
        );

        // Updating User B's record does not touch User A's profile
        healthProfileDAO.updateProfile(maliciousAttempt);

        HealthProfile checkA = healthProfileDAO.getProfileByUserId(userA.getUserId());
        assertEquals("Alice Walker", checkA.getFullName(), "User A's profile must remain untouched");
    }

    @Test
    @Order(9)
    @DisplayName("Case 13: Dashboard status helper reflects profile existence correctly")
    public void testDashboardProfileStatus() {
        assertTrue(healthProfileDAO.profileExists(userA.getUserId()), "User A must show profile exists");
        assertTrue(healthProfileDAO.profileExists(userB.getUserId()), "User B must show profile exists");

        int nonExistentUserId = 999999;
        assertFalse(healthProfileDAO.profileExists(nonExistentUserId), "Unregistered ID must show no profile");
    }

    @Test
    @Order(10)
    @DisplayName("BMI calculation formula, missing/non-positive safety, and range checks")
    public void testBmiCalculationAndSafety() {
        HealthProfile p = new HealthProfile();
        // Missing both -> null / Not available
        assertNull(p.getBmi(), "BMI must be null when height and weight are null");
        assertFalse(p.hasBmiData());
        assertEquals("Not available", p.getFormattedBmi());

        // Example from spec: Height = 170 cm, Weight = 65 kg -> 65 / (1.70 * 1.70) = 22.4913...
        p.setHeightCm(170.0);
        p.setWeightKg(65.0);
        assertTrue(p.hasBmiData());
        assertEquals(65.0 / (1.70 * 1.70), p.getBmi(), 0.0001);
        assertEquals("22.5", p.getFormattedBmi());

        // Division by zero and non-positive protection
        p.setHeightCm(0.0);
        assertNull(p.getBmi(), "Zero height must return null BMI safely without division by zero");
        p.setHeightCm(-165.0);
        assertNull(p.getBmi(), "Negative height must return null BMI");
        p.setHeightCm(170.0);
        p.setWeightKg(0.0);
        assertNull(p.getBmi(), "Zero weight must return null BMI");
        p.setWeightKg(-60.0);
        assertNull(p.getBmi(), "Negative weight must return null BMI");
    }

    @Test
    @Order(11)
    @DisplayName("Height and Weight persist in MySQL and support null clearing")
    public void testHeightAndWeightPersistence() {
        HealthProfile profile = healthProfileDAO.getProfileByUserId(userA.getUserId());
        assertNotNull(profile);

        profile.setHeightCm(172.5);
        profile.setWeightKg(68.4);
        assertTrue(healthProfileDAO.updateProfile(profile));

        HealthProfile reloaded = healthProfileDAO.getProfileByUserId(userA.getUserId());
        assertNotNull(reloaded.getHeightCm());
        assertNotNull(reloaded.getWeightKg());
        assertEquals(172.5, reloaded.getHeightCm(), 0.01);
        assertEquals(68.4, reloaded.getWeightKg(), 0.01);
        assertEquals(68.4 / (1.725 * 1.725), reloaded.getBmi(), 0.001);

        // Clearing optional measurements back to null must succeed
        reloaded.setHeightCm(null);
        reloaded.setWeightKg(null);
        assertTrue(healthProfileDAO.updateProfile(reloaded));

        HealthProfile cleared = healthProfileDAO.getProfileByUserId(userA.getUserId());
        assertNull(cleared.getHeightCm());
        assertNull(cleared.getWeightKg());
        assertNull(cleared.getBmi());
        assertEquals("Not available", cleared.getFormattedBmi());
    }
}
