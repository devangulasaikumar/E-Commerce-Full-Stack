package com.shashi.utility;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Legacy application-wide JDBC connection helper.
 * Credentials can be supplied through environment variables or application.properties.
 */
public class DBUtil {
    private static Connection conn;

    private DBUtil() {
    }

    public static synchronized Connection provideConnection() {
        try {
            if (conn != null && !conn.isClosed()) {
                return conn;
            }

            ResourceBundle rb = null;
            try {
                rb = ResourceBundle.getBundle("application");
            } catch (MissingResourceException ignored) {
                // Environment variables/system properties may provide configuration.
            }

            String url = setting("DB_CONNECTION_STRING", "db.connectionString", rb,
                "jdbc:mysql://localhost:3306/shopping-cart?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
            String driver = setting("DB_DRIVER_NAME", "db.driverName", rb, "com.mysql.cj.jdbc.Driver");
            String username = setting("DB_USERNAME", "db.username", rb, null);
            String password = setting("DB_PASSWORD", "db.password", rb, null);

            if (isPlaceholder(username) || isPlaceholder(password)) {
                throw new IllegalStateException(
                    "Database credentials are not configured. Set DB_USERNAME and DB_PASSWORD, "
                    + "or create src/application.properties from src/application.properties.example.");
            }

            Class.forName(driver);
            conn = DriverManager.getConnection(url, username, password);
            return conn;
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(
                "MySQL JDBC driver is missing. Rebuild the WAR with Maven and verify mysql-connector-j "
                + "is present in WEB-INF/lib.", e);
        } catch (SQLException e) {
            throw new IllegalStateException(
                "Unable to connect to MySQL. Check that MySQL is running, database 'shopping-cart' exists, "
                + "and the configured URL/username/password are correct. MySQL error: " + e.getMessage(), e);
        }
    }

    private static String setting(String envName, String propertyName, ResourceBundle rb, String defaultValue) {
        String value = System.getenv(envName);
        if (value == null || value.trim().isEmpty()) {
            value = System.getProperty(propertyName);
        }
        if ((value == null || value.trim().isEmpty()) && rb != null) {
            try {
                value = rb.getString(propertyName);
            } catch (MissingResourceException ignored) {
                // Use the default or validate required credentials below.
            }
        }
        return value == null || value.trim().isEmpty() ? defaultValue : value.trim();
    }

    private static boolean isPlaceholder(String value) {
        return value == null || value.trim().isEmpty() || value.startsWith("YOUR_");
    }

    // Existing service classes share this legacy connection. Do not close it here.
    public static void closeConnection(Connection con) {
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
