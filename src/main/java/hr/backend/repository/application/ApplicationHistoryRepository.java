package hr.backend.repository.application;

import hr.backend.config.DatabaseConfig;

import java.sql.*;

public class ApplicationHistoryRepository {

    public void save(Long applicationId, String fromStatus, String toStatus, String changedByRole, String rejectionReason) {
        String sql = "INSERT INTO application_history (application_id, from_status, to_status, changed_by_role, rejection_reason) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            ps.setString(2, fromStatus);
            ps.setString(3, toStatus);
            ps.setString(4, changedByRole);
            ps.setString(5, rejectionReason);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка записи истории", e);
        }
    }

    public void findByApplicationId(Long applicationId) {
        // TODO (B): Реализовать возврат списка истории (SELECT * FROM application_history WHERE application_id = ?)
        throw new UnsupportedOperationException("TODO: Реализовать метод для истории");
    }
}