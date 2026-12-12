package hr.backend.repository.analytics;

import hr.backend.config.DatabaseConfig;

import java.sql.*;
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

    public Map<String, Object> analyticsForCompany(String companyId) {
        Map<String, Object> result = new HashMap<>();

        // 1. Вакансии компании по статусам
        Map<String, Integer> vacancies = new HashMap<>();
        String sqlV = "SELECT status, COUNT(*) AS cnt FROM vacancies WHERE company_id = ? GROUP BY status";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlV)) {
            ps.setString(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) vacancies.put(rs.getString("status"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка аналитики компании (вакансии)", e);
        }
        result.put("vacancies", vacancies);

        // 2. Кандидатуры по вакансиям этой компании
        Map<String, Integer> applications = new HashMap<>();
        String sqlA = "SELECT a.status, COUNT(*) AS cnt FROM applications a " +
                "JOIN vacancies v ON a.vacancy_id = v.vacancy_id " +
                "WHERE v.company_id = ? GROUP BY a.status";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlA)) {
            ps.setString(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) applications.put(rs.getString("status"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка аналитики компании (кандидатуры)", e);
        }
        result.put("applications", applications);

        return result;
    }
}