package com.joysistvi.recordingapp.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Centralized MySQL database connection configuration.
 *
 * You can override the defaults with environment variables:
 * DB_URL, DB_USERNAME, and DB_PASSWORD.
 */
public class DbConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/recording_studio_db?useSSL=false&serverTimezone=UTC";
    private static final String DEFAULT_USERNAME = "root";
    private static final String DEFAULT_PASSWORD = "";

    private final String url;
    private final String username;
    private final String password;

    public DbConnection() {
        this.url = getSetting("DB_URL", DEFAULT_URL);
        this.username = getSetting("DB_USERNAME", DEFAULT_USERNAME);
        this.password = getSetting("DB_PASSWORD", DEFAULT_PASSWORD);
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    private static String getSetting(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null ? defaultValue : value;
    }
}
