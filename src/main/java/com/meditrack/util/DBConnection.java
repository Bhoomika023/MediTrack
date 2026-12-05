package com.meditrack.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * DBConnection provides a centralized JDBC connection manager for MediTrack.
 * 
 * It reads configuration parameters from `db.properties` located in the classpath
 * (src/main/resources), ensuring database credentials are not hardcoded.
 */
public class DBConnection {

    private static final String PROPERTIES_FILE = "db.properties";
    private static String url;
    private static String user;
    private static String password;
    private static boolean initialized = false;
    private static String initializationError = null;

    // Static block to initialize database credentials once when class is loaded
    static {
        initialize();
    }

    private static synchronized void initialize() {
        Properties props = new Properties();
        try (InputStream input = DBConnection.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (input == null) {
                initializationError = "Configuration file '" + PROPERTIES_FILE + "' not found in classpath. "
                        + "Please copy db.properties.example to db.properties.";
                System.err.println("[MediTrack DBConnection] ERROR: " + initializationError);
                return;
            }

            props.load(input);

            String driver = props.getProperty("db.driver", "com.mysql.cj.jdbc.Driver");
            url = props.getProperty("db.url");
            user = props.getProperty("db.user");
            password = props.getProperty("db.password");

            // Explicitly load MySQL JDBC Driver class
            Class.forName(driver);
            initialized = true;
            initializationError = null;
            System.out.println("[MediTrack DBConnection] Initialized successfully with driver: " + driver);

        } catch (ClassNotFoundException e) {
            initializationError = "MySQL JDBC Driver not found: " + e.getMessage();
            System.err.println("[MediTrack DBConnection] ERROR: " + initializationError);
        } catch (IOException e) {
            initializationError = "Failed to read database configuration: " + e.getMessage();
            System.err.println("[MediTrack DBConnection] ERROR: " + initializationError);
        }
    }

    /**
     * Obtains a new active connection to the MediTrack database.
     * 
     * @return Connection to MySQL database
     * @throws SQLException if a connection cannot be established
     */
    public static Connection getConnection() throws SQLException {
        if (!initialized) {
            // Retry initialization in case properties file was added dynamically
            initialize();
            if (!initialized) {
                throw new SQLException("Database connection not initialized: " + initializationError);
            }
        }
        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Helper method to safely close a database connection.
     * 
     * @param conn the Connection to close
     */
    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                System.err.println("[MediTrack DBConnection] Error closing connection: " + e.getMessage());
            }
        }
    }

    /**
     * Tests whether the database connection is currently operational.
     * 
     * @return true if connection succeeds and is valid, false otherwise
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed() && conn.isValid(5);
        } catch (SQLException e) {
            System.err.println("[MediTrack DBConnection] Connection test failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Standalone main method to test database connectivity directly from the command line.
     */
    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("   MediTrack - Testing Database Connectivity     ");
        System.out.println("=================================================");
        try (Connection conn = getConnection()) {
            if (conn != null && !conn.isClosed()) {
                System.out.println("Connection SUCCESSFUL!");
                System.out.println("Database Product : " + conn.getMetaData().getDatabaseProductName());
                System.out.println("Database Version : " + conn.getMetaData().getDatabaseProductVersion());
                System.out.println("Connected Catalog : " + conn.getCatalog());
                System.out.println("JDBC Driver Name : " + conn.getMetaData().getDriverName());
            }
        } catch (SQLException e) {
            System.err.println("Connection FAILED!");
            System.err.println("Error Code : " + e.getErrorCode());
            System.err.println("SQL State  : " + e.getSQLState());
            System.err.println("Message    : " + e.getMessage());
        }
    }
}
