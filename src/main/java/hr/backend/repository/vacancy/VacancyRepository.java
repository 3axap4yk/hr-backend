package hr.backend.repository.vacancy;

import hr.backend.config.DatabaseConfig;
import hr.backend.domain.Vacancy;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VacancyRepository {

    public List<Vacancy> findAll() {
        List<Vacancy> vacancies = new ArrayList<>();
        String sql = "SELECT * FROM vacancies ORDER BY vacancy_id";

        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                vacancies.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения вакансий", e);
        }
        return vacancies;
    }

    public Vacancy findById(Long id) {
        String sql = "SELECT * FROM vacancies WHERE vacancy_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения вакансии", e);
        }
        return null;
    }

    /**
     * Читает вакансию с блокировкой строки (SELECT ... FOR UPDATE) до конца транзакции.
     * Пока транзакция держит лок, параллельный close/propose будет ждать её завершения.
     * Если conn == null (используется в подставных репозиториях в тестах) — откатывается к findById.
     */
    public Vacancy findByIdForUpdate(Connection conn, Long id) throws SQLException {
        if (conn == null) {
            return findById(id);
        }
        String sql = "SELECT * FROM vacancies WHERE vacancy_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    public void save(Vacancy v) {
        String sql = "INSERT INTO vacancies (company_id, title, specialization, min_experience_years, salary_budget_max, status) " +
                "VALUES (?, ?, ?, ?, ?, ?) RETURNING vacancy_id";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.companyId);
            ps.setString(2, v.title);
            ps.setString(3, v.specialization);
            ps.setInt(4, v.minExperienceYears);
            ps.setBigDecimal(5, v.salaryBudgetMax);
            ps.setString(6, v.status != null ? v.status : "open");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) v.vacancyId = rs.getLong("vacancy_id");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка сохранения вакансии", e);
        }
    }

    public void updateStatus(Long vacancyId, String status) {
        String sql = "UPDATE vacancies SET status = ? WHERE vacancy_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, vacancyId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка смены статуса вакансии", e);
        }
    }

    /**
     * Меняет статус вакансии, только если сейчас он равен expectedStatus.
     * Возвращает число изменённых строк: 0 значит, статус уже другой (гонка или повторное закрытие).
     */
    public int updateStatusIfCurrent(Connection conn, Long vacancyId, String expectedStatus, String newStatus) throws SQLException {
        String sql = "UPDATE vacancies SET status = ? WHERE vacancy_id = ? AND status = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setLong(2, vacancyId);
            ps.setString(3, expectedStatus);
            return ps.executeUpdate();
        }
    }

    public boolean hasStartedApplication(Long vacancyId) {
        String sql = "SELECT COUNT(*) FROM applications WHERE vacancy_id = ? AND status = 'started'";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, vacancyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка проверки started-кандидатуры", e);
        }
        return false;
    }

    private Vacancy mapRow(ResultSet rs) throws SQLException {
        Vacancy v = new Vacancy();
        v.vacancyId = rs.getLong("vacancy_id");
        v.companyId = rs.getString("company_id");
        v.title = rs.getString("title");
        v.specialization = rs.getString("specialization");
        v.minExperienceYears = rs.getInt("min_experience_years");
        v.salaryBudgetMax = rs.getBigDecimal("salary_budget_max");
        v.status = rs.getString("status");
        return v;
    }
}