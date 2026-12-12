package hr.backend.repository.analytics;

import hr.backend.config.DatabaseConfig;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

public class AnalyticsRepository {

    public Map<String, Integer> countVacanciesByStatus() {
        Map<String, Integer> result = new HashMap<>();
        String sql = "SELECT status, COUNT(*) AS cnt FROM vacancies GROUP BY status";
        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                result.put(rs.getString("status"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка аналитики по вакансиям", e);
        }
        return result;
    }

    public Map<String, Integer> countApplicationsByStatus() {
        Map<String, Integer> result = new HashMap<>();
        String sql = "SELECT status, COUNT(*) AS cnt FROM applications GROUP BY status";
        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                result.put(rs.getString("status"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка аналитики по кандидатурам", e);
        }
        return result;
    }

    // TODO (D): Аналитика для компании (фильтр по company_id через JOIN)
    public void analyticsForCompany(String companyId) {
        throw new UnsupportedOperationException("TODO: Аналитика для конкретной компании");
    }
}