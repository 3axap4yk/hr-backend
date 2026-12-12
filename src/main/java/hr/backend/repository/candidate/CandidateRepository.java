package hr.backend.repository.candidate;

import hr.backend.config.DatabaseConfig;
import hr.backend.domain.Candidate;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CandidateRepository {

    public List<Candidate> findAll() {
        List<Candidate> candidates = new ArrayList<>();
        String sql = "SELECT * FROM candidates";

        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Candidate c = new Candidate();
                c.candidateId = rs.getLong("candidate_id");
                c.name = rs.getString("name");
                c.specialization = rs.getString("specialization");
                c.experienceYears = rs.getInt("experience_years");
                c.salaryExpectation = rs.getBigDecimal("salary_expectation");
                candidates.add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return candidates;
    }

    // TODO (D): Реализовать сохранение кандидата (INSERT)
    public void save(Candidate candidate) {
        throw new UnsupportedOperationException("Метод save еще не реализован");
    }
}