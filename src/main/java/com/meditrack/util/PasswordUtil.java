package com.meditrack.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * PasswordUtil provides secure password hashing and verification using BCrypt.
 * Plain-text passwords are never stored in the database.
 */
public class PasswordUtil {

    // Log rounds factor (12 provides a robust, standard work factor for BCrypt)
    private static final int LOG_ROUNDS = 12;

    /**
     * Hashes a plain-text password using a freshly generated random salt with BCrypt.
     *
     * @param plainTextPassword The raw password provided by user
     * @return Secure salted BCrypt hash string (length 60)
     */
    public static String hashPassword(String plainTextPassword) {
        if (plainTextPassword == null || plainTextPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("Password to hash cannot be null or empty");
        }
        return BCrypt.hashpw(plainTextPassword, BCrypt.gensalt(LOG_ROUNDS));
    }

    /**
     * Verifies whether a plain-text candidate password matches a stored BCrypt hash.
     *
     * @param plainTextPassword The candidate password
     * @param hashedPassword   The stored BCrypt hash from the database
     * @return true if password matches, false otherwise
     */
    public static boolean checkPassword(String plainTextPassword, String hashedPassword) {
        if (plainTextPassword == null || hashedPassword == null || hashedPassword.trim().isEmpty()) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainTextPassword, hashedPassword);
        } catch (IllegalArgumentException e) {
            // Malformed hash string
            return false;
        }
    }
}
