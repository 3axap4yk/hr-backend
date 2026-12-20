package hr.backend.repository.relocation;

import hr.backend.config.DatabaseConfig;
import hr.backend.domain.ChecklistItem;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RelocationChecklistRepository {

    /** Создаёт 4 пункта чек-листа в переданной транзакции. Повтор нарушает UNIQUE (код 23505). */
    public void createDefaultItems(Connection conn, Long applicationId) throws SQLException {
        String sql = "INSERT INTO relocation_checklist_items (application_id, item_name) VALUES " +
                "(?, 'разрешение на работу'), (?, 'виза'), (?, 'жильё'), (?, 'первичное обустройство')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++) {
                ps.setLong(i, applicationId);
            }
            ps.executeUpdate();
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
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения чек-листа", e);
        }
        return list;
    }

    /** Ищет пункт именно этой кандидатуры; null, если пункт чужой или не существует. */
    public ChecklistItem findByApplicationAndItem(Long applicationId, Long itemId) {
        String sql = "SELECT * FROM relocation_checklist_items WHERE application_id = ? AND item_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            ps.setLong(2, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка получения пункта чек-листа", e);
        }
        return null;
    }

    /** Идемпотентно отмечает пункт выполненным. Повторный вызов не создаёт записей и не меняет результат. */
    public ChecklistItem markCompleted(Long applicationId, Long itemId) {
        String sql = "UPDATE relocation_checklist_items SET completed = true " +
                "WHERE application_id = ? AND item_id = ? RETURNING *";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            ps.setLong(2, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка отметки пункта", e);
        }
        return null;
    }

    private ChecklistItem mapRow(ResultSet rs) throws SQLException {
        ChecklistItem item = new ChecklistItem();
        item.itemId = rs.getLong("item_id");
        item.applicationId = rs.getLong("application_id");
        item.itemName = rs.getString("item_name");
        item.completed = rs.getBoolean("completed");
        return item;
    }
}