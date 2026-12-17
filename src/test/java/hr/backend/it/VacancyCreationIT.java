package hr.backend.it;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VacancyCreationIT extends BaseIT {

    @Test
    void companyCreatesVacancy_returns201_withOpenStatusAndCompanyId() throws Exception {
        var body = """
                {"title":"Test Dev","specialization":"Java",
                 "minExperienceYears":3,"salaryBudgetMax":200000}
                """;
        var response = post("/api/vacancies", "company", "C1", body);

        assertEquals(201, response.statusCode());
        var json = MAPPER.readTree(response.body());
        assertTrue(json.get("vacancyId").asLong() > 0);
        assertEquals("C1", json.get("companyId").asText());
        assertEquals("Test Dev", json.get("title").asText());
        assertEquals("open", json.get("status").asText());
    }

    @Test
    void recruiterCannotCreateVacancy_returns403() throws Exception {
        var body = """
                {"title":"X","specialization":"Java","minExperienceYears":1,"salaryBudgetMax":100000}
                """;
        var response = post("/api/vacancies", "recruiter", null, body);
        assertEquals(403, response.statusCode());
    }

    @Test
    void invalidFields_return400() throws Exception {
        var r1 = post("/api/vacancies", "company", "C1",
                "{\"title\":\"\",\"specialization\":\"Java\",\"minExperienceYears\":1,\"salaryBudgetMax\":100000}");
        assertEquals(400, r1.statusCode(), "пустой title → 400");

        var r2 = post("/api/vacancies", "company", "C1",
                "{\"title\":\"X\",\"specialization\":\"\",\"minExperienceYears\":1,\"salaryBudgetMax\":100000}");
        assertEquals(400, r2.statusCode(), "пустая specialization → 400");

        var r3 = post("/api/vacancies", "company", "C1",
                "{\"title\":\"X\",\"specialization\":\"Java\",\"minExperienceYears\":-1,\"salaryBudgetMax\":100000}");
        assertEquals(400, r3.statusCode(), "отрицательный опыт → 400");

        var r4 = post("/api/vacancies", "company", "C1",
                "{\"title\":\"X\",\"specialization\":\"Java\",\"minExperienceYears\":1,\"salaryBudgetMax\":0}");
        assertEquals(400, r4.statusCode(), "бюджет 0 → 400");
    }

    @Test
    void unknownCompany_returns404() throws Exception {
        var body = """
                {"title":"X","specialization":"Java","minExperienceYears":1,"salaryBudgetMax":100000}
                """;
        var response = post("/api/vacancies", "company", "C999", body);
        assertEquals(404, response.statusCode());
    }
}