package hr.backend.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConfig {
    private static final String URL = System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/bridge360");
    private static final String USER = System.getenv().getOrDefault("DB_USER", "bridge360");
    private static final String PASSWORD = System.getenv().getOrDefault("DB_PASSWORD", "bridge360");

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}