package hr.backend.repository.application;

import hr.backend.config.DatabaseConfig;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    public List<Map<String, Object>> findByApplicationId(Long applicationId) {
        List<Map<String, Object>> history = new ArrayList<>();
        String sql = "SELECT * FROM application_history WHERE application_id = ? ORDER BY changed_at ASC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("historyId", rs.getLong("history_id"));
                    item.put("fromStatus", rs.getString("from_status"));
                    item.put("toStatus", rs.getString("to_status"));
                    item.put("changedByRole", rs.getString("changed_by_role"));
                    item.put("rejectionReason", rs.getString("rejection_reason"));
                    item.put("changedAt", rs.getObject("changed_at", java.time.OffsetDateTime.class));
                    history.add(item);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения истории", e);
        }
        return history;
    }
}