package hr.backend.repository.vacancy;

import hr.backend.config.DatabaseConfig;
import hr.backend.domain.Vacancy;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VacancyRepository {

    public List<Vacancy> findAll() {
        List<Vacancy> vacancies = new ArrayList<>();
        String sql = "SELECT * FROM vacancies";

        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Vacancy v = new Vacancy();
                v.vacancyId = rs.getLong("vacancy_id");
                v.companyId = rs.getString("company_id");
                v.title = rs.getString("title");
                v.specialization = rs.getString("specialization");
                v.minExperienceYears = rs.getInt("min_experience_years");
                v.salaryBudgetMax = rs.getBigDecimal("salary_budget_max");
                v.status = rs.getString("status");
                vacancies.add(v);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return vacancies;
    }

    // TODO (D): Реализовать сохранение вакансии (INSERT)
    public void save(Vacancy vacancy) {
        throw new UnsupportedOperationException("Метод save еще не реализован");
    }
}