package hr.backend.it;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Доп. задания 14 (CSV) и 15 (proposals-by-vacancy).
 * Требует: docker compose up -d + запущенное приложение.
 * Рекомендуется запускать после ApplicationsIT (там уже созданы кандидатуры на V1).
 * Запуск: mvn test -Dtest=ExtraTasksIT
 */
class ExtraTasksIT extends BaseIT {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void csvExportForVacancy() throws Exception {
        var response = get("/api/vacancies/1/applications.csv", "recruiter", null);
        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("text/csv"));
        String csv = response.body();
        assertTrue(csv.startsWith("applicationId,candidateId,candidateName,specialization,experienceYears,salaryExpectation,status"),
                "Ожидался заголовок CSV, получено: " + csv);
        // В V1 после ApplicationsIT есть кандидатуры (K1 rejected, K2 started)
        assertTrue(csv.contains("rejected") || csv.contains("started"),
                "В CSV должны быть статусы кандидатур V1, получено: " + csv);
    }

    @Test
    void csvForForeignCompanyForbidden() throws Exception {
        var response = get("/api/vacancies/1/applications.csv", "company", "C2");
        assertEquals(403, response.statusCode());
    }

    @Test
    void csvForUnknownVacancyNotFound() throws Exception {
        var response = get("/api/vacancies/9999/applications.csv", "recruiter", null);
        assertEquals(404, response.statusCode());
    }

    @Test
    void proposalsByVacancyForRecruiter() throws Exception {
        var response = get("/api/analytics/proposals-by-vacancy", "recruiter", null);
        assertEquals(200, response.statusCode(), response.body());
        JsonNode tree = MAPPER.readTree(response.body());
        assertTrue(tree.isArray());
        assertTrue(tree.size() >= 2, "Ожидались как минимум V1 и V2");
        for (JsonNode item : tree) {
            assertTrue(item.has("vacancyId"));
            assertTrue(item.has("title"));
            assertTrue(item.has("companyId"));
            assertTrue(item.has("proposals"));
            assertTrue(item.get("proposals").isInt());
        }
    }

    @Test
    void proposalsByVacancyForCompanyScoped() throws Exception {
        var response = get("/api/analytics/proposals-by-vacancy", "company", "C1");
        assertEquals(200, response.statusCode(), response.body());
        JsonNode tree = MAPPER.readTree(response.body());
        assertTrue(tree.isArray());
        for (JsonNode item : tree) {
            assertEquals("C1", item.get("companyId").asText(),
                    "Компания C1 должна видеть только свои вакансии");
        }
    }
}