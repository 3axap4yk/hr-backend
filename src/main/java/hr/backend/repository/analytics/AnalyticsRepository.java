package hr.backend.repository.analytics;

import hr.backend.config.DatabaseConfig;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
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

    /**
     * Количество предложений (кандидатур) по каждой вакансии.
     * companyId == null — по всем вакансиям; иначе — только по вакансиям этой компании.
     * Вакансии без предложений возвращаются с нулём.
     */
    public List<Map<String, Object>> countProposalsByVacancy(String companyId) {
        List<Map<String, Object>> result = new ArrayList<>();
        String sql;
        if (companyId == null) {
            sql = "SELECT v.vacancy_id, v.title, v.company_id, COUNT(a.application_id) AS proposals " +
                    "FROM vacancies v LEFT JOIN applications a ON a.vacancy_id = v.vacancy_id " +
                    "GROUP BY v.vacancy_id, v.title, v.company_id ORDER BY v.vacancy_id";
        } else {
            sql = "SELECT v.vacancy_id, v.title, v.company_id, COUNT(a.application_id) AS proposals " +
                    "FROM vacancies v LEFT JOIN applications a ON a.vacancy_id = v.vacancy_id " +
                    "WHERE v.company_id = ? " +
                    "GROUP BY v.vacancy_id, v.title, v.company_id ORDER BY v.vacancy_id";
        }
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (companyId != null) {
                ps.setString(1, companyId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("vacancyId", rs.getLong("vacancy_id"));
                    item.put("title", rs.getString("title"));
                    item.put("companyId", rs.getString("company_id"));
                    item.put("proposals", rs.getInt("proposals"));
                    result.add(item);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка аналитики предложений по вакансиям", e);
        }
        return result;
    }
}