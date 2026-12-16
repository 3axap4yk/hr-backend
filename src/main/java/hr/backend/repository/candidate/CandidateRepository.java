package hr.backend.repository.candidate;

import hr.backend.config.DatabaseConfig;
import hr.backend.domain.Candidate;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CandidateRepository {

    public List<Candidate> findAll() {
        List<Candidate> candidates = new ArrayList<>();
        String sql = "SELECT * FROM candidates ORDER BY candidate_id";
        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) candidates.add(mapRow(rs));
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения кандидатов", e);
        }
        return candidates;
    }

    public Candidate findById(Long id) {
        String sql = "SELECT * FROM candidates WHERE candidate_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения кандидата", e);
        }
        return null;
    }

    public void save(Candidate c) {
        String sql = "INSERT INTO candidates (name, specialization, experience_years, salary_expectation) " +
                "VALUES (?, ?, ?, ?) RETURNING candidate_id";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.name);
            ps.setString(2, c.specialization);
            ps.setInt(3, c.experienceYears);
            ps.setBigDecimal(4, c.salaryExpectation);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) c.candidateId = rs.getLong("candidate_id");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка сохранения кандидата", e);
        }
    }

    /** Есть ли кандидатура этого кандидата на вакансии этой компании (один JOIN вместо цикла). */
    public boolean existsCandidateInCompany(Long candidateId, String companyId) {
        String sql = "SELECT 1 FROM applications a JOIN vacancies v ON a.vacancy_id = v.vacancy_id " +
                "WHERE a.candidate_id = ? AND v.company_id = ? LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, candidateId);
            ps.setString(2, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка проверки доступа компании к кандидату", e);
        }
    }

    private Candidate mapRow(ResultSet rs) throws SQLException {
        Candidate c = new Candidate();
        c.candidateId = rs.getLong("candidate_id");
        c.name = rs.getString("name");
        c.specialization = rs.getString("specialization");
        c.experienceYears = rs.getInt("experience_years");
        c.salaryExpectation = rs.getBigDecimal("salary_expectation");
        return c;
    }
}