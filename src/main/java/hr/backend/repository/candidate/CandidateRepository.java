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

    public List<Candidate> findMatchingCandidates(Long vacancyId) {
        // В этом классе возвращаем сырой список, но с баллами B/T будут работать через Service.
        // Для чистоты архитектуры лучше сделать отдельный DTO (MatchResult), но для MVP пойдёт.
        List<Candidate> list = new ArrayList<>();
        String sql = "SELECT c.*, " +
                "CASE WHEN LOWER(TRIM(c.specialization)) = LOWER(TRIM(v.specialization)) THEN 1 ELSE 0 END AS spec_score, " +
                "CASE WHEN c.experience_years >= v.min_experience_years THEN 1 ELSE 0 END AS exp_score, " +
                "CASE WHEN c.salary_expectation <= v.salary_budget_max THEN 1 ELSE 0 END AS sal_score " +
                "FROM candidates c, vacancies v WHERE v.vacancy_id = ? " +
                "ORDER BY (spec_score + exp_score + sal_score) DESC, c.candidate_id ASC";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, vacancyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Candidate c = mapRow(rs);
                    // TODO (B): Здесь B должен взять rs.getInt("spec_score"), exp_score, sal_score
                    // и сформировать объект с объяснением по каждому критерию.
                    list.add(c);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка подбора кандидатов", e);
        }
        return list;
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