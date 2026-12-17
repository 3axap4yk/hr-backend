package hr.backend.it;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VacancyCardIT extends BaseIT {

    @Test
    void recruiterSeesVacancyCard() throws Exception {
        long id = createVacancy("C1", unique("Card"));
        var response = get("/api/vacancies/" + id, "recruiter", null);
        assertEquals(200, response.statusCode());
        var json = MAPPER.readTree(response.body());
        assertEquals(id, json.get("vacancyId").asLong());
        assertEquals("C1", json.get("companyId").asText());
        assertTrue(json.has("applications"));
    }

    @Test
    void companySeesOwnVacancyCard() throws Exception {
        long id = createVacancy("C1", unique("Own"));
        var response = get("/api/vacancies/" + id, "company", "C1");
        assertEquals(200, response.statusCode());
    }

    @Test
    void companyCannotSeeAnotherCompanyVacancy_returns403() throws Exception {
        long id = createVacancy("C1", unique("Foreign"));
        var response = get("/api/vacancies/" + id, "company", "C2");
        assertEquals(403, response.statusCode());
    }

    @Test
    void unknownVacancy_returns404() throws Exception {
        var response = get("/api/vacancies/999999", "recruiter", null);
        assertEquals(404, response.statusCode());
    }
}