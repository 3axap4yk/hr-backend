package hr.backend.repository.application;

import hr.backend.config.DatabaseConfig;
import hr.backend.domain.Application;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApplicationRepository {

    public Application findById(Long id) {
        String sql = "SELECT * FROM applications WHERE application_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения кандидатуры", e);
        }
        return null;
    }

    public List<Application> findByVacancyId(Long vacancyId) {
        List<Application> list = new ArrayList<>();
        String sql = "SELECT * FROM applications WHERE vacancy_id = ? ORDER BY application_id";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, vacancyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения кандидатур по вакансии", e);
        }
        return list;
    }

    public List<Map<String, Object>> findDetailedByVacancyId(Long vacancyId) {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT a.*, c.name AS candidate_name, c.specialization AS candidate_specialization, " +
                "c.experience_years AS candidate_experience, c.salary_expectation AS candidate_salary " +
                "FROM applications a JOIN candidates c ON a.candidate_id = c.candidate_id " +
                "WHERE a.vacancy_id = ? ORDER BY a.application_id";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, vacancyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("applicationId", rs.getLong("application_id"));
                    item.put("status", rs.getString("status"));
                    item.put("candidateId", rs.getLong("candidate_id"));
                    item.put("candidateName", rs.getString("candidate_name"));
                    item.put("candidateSpecialization", rs.getString("candidate_specialization"));
                    item.put("candidateExperience", rs.getInt("candidate_experience"));
                    item.put("candidateSalary", rs.getBigDecimal("candidate_salary"));
                    list.add(item);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения деталей кандидатур", e);
        }
        return list;
    }

    public void save(Application app) {
        String sql = "INSERT INTO applications (vacancy_id, candidate_id, status) VALUES (?, ?, ?) RETURNING application_id";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, app.vacancyId);
            ps.setLong(2, app.candidateId);
            ps.setString(3, app.status != null ? app.status : "proposed");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) app.applicationId = rs.getLong("application_id");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка сохранения кандидатуры", e);
        }
    }

    public void updateStatus(Long id, String status) {
        String sql = "UPDATE applications SET status = ?, updated_at = now() WHERE application_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка смены статуса кандидатуры", e);
        }
    }

    public boolean existsByVacancyAndCandidate(Long vacancyId, Long candidateId) {
        String sql = "SELECT COUNT(*) FROM applications WHERE vacancy_id = ? AND candidate_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, vacancyId);
            ps.setLong(2, candidateId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка проверки дубля кандидатуры", e);
        }
        return false;
    }

    private Application mapRow(ResultSet rs) throws SQLException {
        Application a = new Application();
        a.applicationId = rs.getLong("application_id");
        a.vacancyId = rs.getLong("vacancy_id");
        a.candidateId = rs.getLong("candidate_id");
        a.status = rs.getString("status");
        a.createdAt = rs.getObject("created_at", java.time.OffsetDateTime.class);
        a.updatedAt = rs.getObject("updated_at", java.time.OffsetDateTime.class);
        return a;
    }
}