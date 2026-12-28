package com.shashi.utility;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Creates JDBC connections using application.properties or environment variables.
 * Environment variables take precedence so production credentials need not be
 * committed to source control.
 */
public class DBUtil {

    private static final String DEFAULT_URL =
        "jdbc:mysql://localhost:3306/shopping-cart?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";

    private DBUtil() {
    }

    public static Connection provideConnection() {
        ResourceBundle rb = null;
        try {
            rb = ResourceBundle.getBundle("application");
        } catch (MissingResourceException ignored) {
            // Environment variables can supply all required settings.
        }

        String url = setting("DB_CONNECTION_STRING", "db.connectionString", rb, DEFAULT_URL);
        String driver = setting("DB_DRIVER_NAME", "db.driverName", rb, DEFAULT_DRIVER);
        String username = setting("DB_USERNAME", "db.username", rb, null);
        String password = setting("DB_PASSWORD", "db.password", rb, null);

        if (isPlaceholder(username) || isPlaceholder(password)) {
            throw new IllegalStateException(
                "Database credentials are not configured. Set DB_USERNAME and DB_PASSWORD environment variables "
                + "or update db.username and db.password in application.properties.");
        }

        try {
            Class.forName(driver);
            return DriverManager.getConnection(url, username, password);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(
                "MySQL JDBC driver '" + driver + "' is missing. Rebuild the WAR with Maven and confirm "
                + "mysql-connector-j is packaged in WEB-INF/lib.", e);
        } catch (SQLException e) {
            throw new IllegalStateException(
                "Unable to connect to MySQL. Check that MySQL is running, the 'shopping-cart' database exists, "
                + "and the URL/credentials are correct. Database error: " + e.getMessage(), e);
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
                // Use default or report missing credentials below.
            }
        }
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value.trim();
    }

    private static boolean isPlaceholder(String value) {
        return value == null || value.trim().isEmpty() || value.startsWith("YOUR_");
    }

    public static void closeConnection(Connection con) {
        if (con != null) {
            try {
                con.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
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
