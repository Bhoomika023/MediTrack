package com.meditrack.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Automated JUnit 5 test verifying JDBC database connectivity to meditrack_db.
 */
public class DBConnectionTest {

    @Test
    @DisplayName("Verify that DBConnection returns an active, non-null Connection")
    public void testGetConnection() {
        try (Connection conn = DBConnection.getConnection()) {
            assertNotNull(conn, "Connection should not be null");
            assertFalse(conn.isClosed(), "Connection should be open");
            assertTrue(conn.isValid(3), "Connection should be valid within 3 seconds");
        } catch (SQLException e) {
            throw new AssertionError("Database connection failed. Ensure MySQL is running and db.properties is correct: " + e.getMessage(), e);
        }
    }

    @Test
    @DisplayName("Verify that DBConnection.testConnection() returns true")
    public void testTestConnectionHelper() {
        boolean isConnected = DBConnection.testConnection();
        assertTrue(isConnected, "DBConnection.testConnection() must return true when MySQL is reachable");
    }
}
