package com.shashi.utility;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

public class DBUtil {
    private static Connection conn;

    public DBUtil() {
    }

    /**
     * Returns the application's MySQL connection.
     *
     * Configuration is loaded from src/application.properties. A connection
     * failure is reported as an explicit startup/runtime error instead of
     * returning null and causing a NullPointerException in DAO classes.
     */
    public static synchronized Connection provideConnection() {
        try {
            if (conn != null && !conn.isClosed()) {
                return conn;
            }

            final ResourceBundle rb;
            try {
                rb = ResourceBundle.getBundle("application");
            } catch (MissingResourceException e) {
                throw new IllegalStateException(
                    "Missing application.properties. Place it in the Java classpath (src/application.properties).", e);
            }

            String connectionString = getRequiredProperty(rb, "db.connectionString");
            String driverName = getRequiredProperty(rb, "db.driverName");
            String username = getRequiredProperty(rb, "db.username");
            String password = getRequiredProperty(rb, "db.password");

            if (username.startsWith("YOUR_") || password.startsWith("YOUR_")) {
                throw new IllegalStateException(
                    "Database credentials are still placeholders. Update db.username and db.password in application.properties.");
            }

            try {
                Class.forName(driverName);
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(
                    "MySQL JDBC driver not found: " + driverName
                    + ". Ensure MySQL Connector/J is included in the deployed application.", e);
            }

            conn = DriverManager.getConnection(connectionString, username, password);
            return conn;
        } catch (SQLException e) {
            throw new IllegalStateException(
                "Could not connect to MySQL. Verify that MySQL is running, database 'shopping-cart' exists, "
                + "and db.connectionString/db.username/db.password in application.properties are correct. "
                + "MySQL reported: " + e.getMessage(), e);
        }
    }

    private static String getRequiredProperty(ResourceBundle rb, String key) {
        String value;
        try {
            value = rb.getString(key);
        } catch (MissingResourceException e) {
            throw new IllegalStateException("Missing required setting '" + key + "' in application.properties.", e);
        }

        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("Setting '" + key + "' is blank in application.properties.");
        }
        return value.trim();
    }

    public static void closeConnection(Connection con) {
        // The application currently shares one connection for its lifetime.
        // Do not close it from individual service methods.
    }

    public static void closeConnection(ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public static void closeConnection(PreparedStatement ps) {
        if (ps != null) {
            try {
                ps.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
