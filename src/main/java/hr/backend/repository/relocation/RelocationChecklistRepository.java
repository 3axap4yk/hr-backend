package hr.backend.repository.relocation;

import hr.backend.config.DatabaseConfig;
import hr.backend.domain.ChecklistItem;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RelocationChecklistRepository {

    public void createDefaultItems(Long applicationId) {
        String sql = "INSERT INTO relocation_checklist_items (application_id, item_name) VALUES " +
                "(?, 'разрешение на работу'), (?, 'виза'), (?, 'жильё'), (?, 'первичное обустройство')";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            ps.setLong(2, applicationId);
            ps.setLong(3, applicationId);
            ps.setLong(4, applicationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка создания чек-листа", e);
        }
    }

    public List<ChecklistItem> findByApplicationId(Long applicationId) {
        List<ChecklistItem> list = new ArrayList<>();
        String sql = "SELECT * FROM relocation_checklist_items WHERE application_id = ? ORDER BY item_id";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChecklistItem item = new ChecklistItem();
                    item.itemId = rs.getLong("item_id");
                    item.applicationId = rs.getLong("application_id");
                    item.itemName = rs.getString("item_name");
                    item.completed = rs.getBoolean("completed");
                    list.add(item);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения чек-листа", e);
        }
        return list;
    }

    public void markCompleted(Long itemId) {
        String sql = "UPDATE relocation_checklist_items SET completed = true WHERE item_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, itemId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка отметки пункта", e);
        }
    }
}