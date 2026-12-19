package hr.backend.config;

import hr.backend.domain.exception.BadRequestException;
import hr.backend.domain.exception.ConflictException;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Выполняет несколько операций с БД одной транзакцией.
 * Всё успешно: commit. Любая ошибка: rollback, ничего не сохраняется.
 */
public final class Transaction {

    private static final String UNIQUE_VIOLATION = "23505";
    private static final String STRING_TOO_LONG = "22001";

    private Transaction() {
    }

    @FunctionalInterface
    public interface Work<T> {
        T execute(Connection conn) throws SQLException;
    }

    public static <T> T run(Work<T> work) {
        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                T result = work.execute(conn);
                conn.commit();
                return result;
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw translate(e);
            } catch (RuntimeException | Error e) {
                rollbackQuietly(conn);
                throw e;
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /**
     * Нарушение уникальности → конфликт (409).
     * Слишком длинное значение поля → некорректный ввод (400).
     * Остальные ошибки БД → сбой сервера (500).
     */
    private static RuntimeException translate(SQLException e) {
        if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
            return new ConflictException("Такая запись уже существует");
        }
        if (STRING_TOO_LONG.equals(e.getSQLState())) {
            return new BadRequestException("Слишком длинное значение поля");
        }
        return new RuntimeException("Ошибка базы данных", e);
    }

    private static void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // соединение всё равно закрывается, незавершённая транзакция откатится
        }
    }
}