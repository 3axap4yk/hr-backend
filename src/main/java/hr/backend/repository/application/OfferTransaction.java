package hr.backend.repository.application;

import hr.backend.config.DatabaseConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class OfferTransaction {

    public void confirmOffer(Long applicationId, String changedByRole) {
        Connection conn = null;
        try {
            conn = DatabaseConfig.getConnection();
            conn.setAutoCommit(false); // Начинаем транзакцию

            // 1. Обновляем статус
            String sqlUpdate = "UPDATE applications SET status = 'offer_confirmed', updated_at = now() WHERE application_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                ps.setLong(1, applicationId);
                ps.executeUpdate();
            }

            // 2. Создаем 4 пункта чек-листа
            String sqlChecklist = "INSERT INTO relocation_checklist_items (application_id, item_name) VALUES " +
                    "(?, 'разрешение на работу'), (?, 'виза'), (?, 'жильё'), (?, 'первичное обустройство')";
            try (PreparedStatement ps = conn.prepareStatement(sqlChecklist)) {
                ps.setLong(1, applicationId);
                ps.setLong(2, applicationId);
                ps.setLong(3, applicationId);
                ps.setLong(4, applicationId);
                ps.executeUpdate();
            }

            // 3. Записываем в историю
            String sqlHistory = "INSERT INTO application_history (application_id, from_status, to_status, changed_by_role) " +
                    "VALUES (?, 'accepted', 'offer_confirmed', ?)";
            try (PreparedStatement ps = conn.prepareStatement(sqlHistory)) {
                ps.setLong(1, applicationId);
                ps.setString(2, changedByRole);
                ps.executeUpdate();
            }

            conn.commit(); // Фиксируем всё
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            throw new RuntimeException("Ошибка подтверждения офера (транзакция откатилась)", e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }
}