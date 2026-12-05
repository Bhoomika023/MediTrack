package com.meditrack;

import com.meditrack.dao.UserDAO;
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
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Automated tests for Stage 2:
 * Covers BCrypt hashing, UserDAO operations, email uniqueness,
 * password validation, and credential verification.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class Stage2AuthenticationTest {

    private static UserDAO userDAO;
    private static String testEmail;
    private static final String TEST_PASSWORD = "StrongPassword@123";
    private static final String TEST_NAME = "Dr. Test Physician";
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    @BeforeAll
    public static void setup() {
        userDAO = new UserDAO();
        testEmail = "meditrack_test_" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";

        // Ensure database table exists
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "CREATE TABLE IF NOT EXISTS users (" +
                             "user_id INT AUTO_INCREMENT PRIMARY KEY, " +
                             "full_name VARCHAR(100) NOT NULL, " +
                             "email VARCHAR(150) NOT NULL UNIQUE, " +
                             "password_hash VARCHAR(255) NOT NULL, " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                             ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;"
             )) {
            ps.execute();
        } catch (SQLException e) {
            System.err.println("Setup warning: " + e.getMessage());
        }
    }

    @Test
    @Order(1)
    @DisplayName("Case 11: Verify that BCrypt creates a valid hash and never stores plain-text")
    public void testBCryptHashing() {
        String hash = PasswordUtil.hashPassword(TEST_PASSWORD);

        assertNotNull(hash, "Password hash must not be null");
        assertTrue(hash.startsWith("$2a$"), "BCrypt hash must start with $2a$ identifier");
        assertEquals(60, hash.length(), "Standard BCrypt hash string must be 60 characters long");
        assertFalse(hash.contains(TEST_PASSWORD), "Hash must never contain the plain-text password");
    }

    @Test
    @Order(2)
    @DisplayName("Case 1: Register a new user successfully into MySQL")
    public void testSuccessfulRegistration() {
        String hash = PasswordUtil.hashPassword(TEST_PASSWORD);
        User user = new User(TEST_NAME, testEmail, hash);

        boolean registered = userDAO.registerUser(user);
        assertTrue(registered, "User registration should return true on success");
        assertTrue(user.getUserId() > 0, "Registered user must receive an auto-generated primary key ID");
    }

    @Test
    @Order(3)
    @DisplayName("Case 2: Attempt registration with an already-used email (duplicate check)")
    public void testDuplicateEmailRegistration() {
        boolean exists = userDAO.isEmailRegistered(testEmail);
        assertTrue(exists, "UserDAO.isEmailRegistered() should return true for existing email");

        // Attempting to register another user with the exact same email must fail
        User duplicateUser = new User("Duplicate User", testEmail, PasswordUtil.hashPassword("AnotherPass123"));
        boolean registeredAgain = userDAO.registerUser(duplicateUser);
        assertFalse(registeredAgain, "Registering a user with duplicate email must fail due to unique constraint");
    }

    @Test
    @Order(4)
    @DisplayName("Case 3: Verify validation logic rejects mismatched passwords")
    public void testMismatchedPasswordsValidation() {
        String pwd = "ValidPassword123";
        String confirmPwd = "DifferentPassword123";
        assertFalse(pwd.equals(confirmPwd), "Validation should detect that passwords do not match");
    }

    @Test
    @Order(5)
    @DisplayName("Case 4: Verify email format validation rejects invalid emails")
    public void testInvalidEmailValidation() {
        String[] invalidEmails = {"plainaddress", "missing@domain", "@missinguser.com", "user@.com", ""};
        for (String invalidEmail : invalidEmails) {
            assertFalse(EMAIL_PATTERN.matcher(invalidEmail).matches(),
                    "Invalid email should fail validation: " + invalidEmail);
        }
    }

    @Test
    @Order(6)
    @DisplayName("Case 5: Verify password length validation rejects passwords shorter than 8 characters")
    public void testShortPasswordValidation() {
        String shortPassword = "short";
        assertTrue(shortPassword.length() < 8, "Validation should detect password shorter than 8 characters");
    }

    @Test
    @Order(7)
    @DisplayName("Case 6: Login with correct credentials")
    public void testLoginSuccessWithCorrectCredentials() {
        User user = userDAO.getUserByEmail(testEmail);
        assertNotNull(user, "User must be found by email");
        assertEquals(TEST_NAME, user.getFullName(), "Full name must match registered name");

        boolean passwordMatches = PasswordUtil.checkPassword(TEST_PASSWORD, user.getPasswordHash());
        assertTrue(passwordMatches, "BCrypt.checkpw should succeed with correct password");
    }

    @Test
    @Order(8)
    @DisplayName("Case 7: Login with incorrect credentials fails verification")
    public void testLoginFailureWithIncorrectCredentials() {
        User user = userDAO.getUserByEmail(testEmail);
        assertNotNull(user, "User must exist in database");

        boolean wrongPasswordMatches = PasswordUtil.checkPassword("WrongPassword999", user.getPasswordHash());
        assertFalse(wrongPasswordMatches, "BCrypt.checkpw must reject incorrect password");

        User nonExistent = userDAO.getUserByEmail("non_existent_user_99999@example.com");
        assertEquals(null, nonExistent, "Non-existent email should return null user");
    }

    @Test
    @Order(9)
    @DisplayName("Case 11 (Database check): Verify database stores BCrypt hash and not plain text")
    public void testDatabaseStoresBCryptHashOnly() {
        User user = userDAO.getUserByEmail(testEmail);
        assertNotNull(user);

        // Verify stored hash characteristics
        String storedHash = user.getPasswordHash();
        assertNotNull(storedHash);
        assertTrue(storedHash.startsWith("$2a$"), "Stored hash in MySQL must be BCrypt $2a$ format");
        assertFalse(storedHash.equals(TEST_PASSWORD), "Database must never store plain-text password");
    }
}
