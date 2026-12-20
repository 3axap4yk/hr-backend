package hr.backend.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConfig {

    private static final HikariDataSource DATA_SOURCE;

    static {
        Properties props = loadProperties();
        String url = envOrDefault("DB_URL", props.getProperty("db.url", "jdbc:postgresql://localhost:5432/bridge360"));
        String user = envOrDefault("DB_USER", props.getProperty("db.user", "bridge360"));
        String password = envOrDefault("DB_PASSWORD", props.getProperty("db.password", "bridge360"));

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(Integer.parseInt(envOrDefault("DB_POOL_SIZE", "10")));
        config.setMinimumIdle(2);
        config.setConnectionTimeout(10_000);
        config.setIdleTimeout(600_000);
        config.setMaxLifetime(1_800_000);
        config.setPoolName("hr-backend-pool");
        DATA_SOURCE = new HikariDataSource(config);
    }

    private DatabaseConfig() {
    }

    public static Connection getConnection() throws SQLException {
        return DATA_SOURCE.getConnection();
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = DatabaseConfig.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // если файла нет — используем значения по умолчанию
        }
        return props;
    }
}