package hr.backend.it;

import hr.backend.config.DatabaseConfig;
import hr.backend.config.Transaction;
import hr.backend.domain.Application;
import hr.backend.domain.exception.ConflictException;
import hr.backend.repository.application.ApplicationHistoryRepository;
import hr.backend.repository.application.ApplicationRepository;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Проверяет транзакции напрямую в БД (HTTP не нужен). Нужна запущенная БД с сидом. */
class TransactionIT {

    private final ApplicationRepository applications = new ApplicationRepository();
    private final ApplicationHistoryRepository history = new ApplicationHistoryRepository();

    /** Маркер, которым тест откатывает транзакцию после проверок. */
    private static final class Rollback extends RuntimeException {
    }

    @Test
    void errorOnLaterStepRollsBackEarlierSteps() throws Exception {
        long appsBefore = count("applications");
        long historyBefore = count("application_history");

        assertThrows(IllegalStateException.class, () -> Transaction.run(conn -> {
            Application app = application(2L, newCandidate(conn));
            applications.save(conn, app);
            history.save(conn, app.applicationId, null, "proposed", "recruiter", null);
            throw new IllegalStateException("искусственная ошибка на последнем шаге");
        }));

        assertEquals(appsBefore, count("applications"));
        assertEquals(historyBefore, count("application_history"));
    }

    @Test
    void duplicatePairBecomesConflictAndRollsBack() throws Exception {
        long appsBefore = count("applications");

        assertThrows(ConflictException.class, () -> Transaction.run(conn -> {
            long candidateId = newCandidate(conn);
            applications.save(conn, application(2L, candidateId));
            applications.save(conn, application(2L, candidateId));
            return null;
        }));

        assertEquals(appsBefore, count("applications"));
    }

    @Test
    void statusChangesOnlyFromExpectedStatus() {
        assertThrows(Rollback.class, () -> Transaction.run(conn -> {
            Application app = application(2L, newCandidate(conn));
            applications.save(conn, app);

            assertEquals(0, applications.updateStatusIfCurrent(conn, app.applicationId, "accepted", "offer_confirmed"));
            assertEquals(1, applications.updateStatusIfCurrent(conn, app.applicationId, "proposed", "accepted"));
            assertEquals(0, applications.updateStatusIfCurrent(conn, app.applicationId, "proposed", "rejected"));
            throw new Rollback();
        }));
    }

    private static Application application(long vacancyId, long candidateId) {
        Application app = new Application();
        app.vacancyId = vacancyId;
        app.candidateId = candidateId;
        app.status = "proposed";
        return app;
    }

    /** Новый кандидат внутри той же транзакции: откатывается вместе с ней, коллизий пар не бывает. */
    private static long newCandidate(Connection conn) throws SQLException {
        String sql = "INSERT INTO candidates (name, specialization, experience_years, salary_expectation) "
                + "VALUES ('Тест', 'Java', 1, 100000) RETURNING candidate_id";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static long count(String table) throws SQLException {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
