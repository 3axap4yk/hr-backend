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
        // 1. Создаём свою вакансию (C1) и кандидата
        long vacancyId = createVacancy("C1", unique("CsvVac"));
        long candidateId = createCandidate(unique("CsvCand"));
        propose(vacancyId, candidateId);   // создаёт кандидатуру (status=proposed)

        // 2. GET CSV
        var response = get("/api/vacancies/" + vacancyId + "/applications.csv", "recruiter", null);
        assertEquals(200, response.statusCode());

        String csv = response.body();
        assertTrue(csv.contains("applicationId,candidateId,candidateName,specialization,experienceYears,salaryExpectation,status"),
                "должен быть заголовок CSV");
        assertTrue(csv.contains("proposed"),
                "в CSV должен быть статус proposed для созданной кандидатуры");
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