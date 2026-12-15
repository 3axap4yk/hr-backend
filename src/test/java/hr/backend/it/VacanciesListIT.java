package hr.backend.it;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VacanciesListIT extends BaseIT {

    @Test
    void recruiterSeesAllVacancies() throws Exception {
        var response = get("/api/vacancies", "recruiter", null);
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Java-разработчик"), "Должна быть V1");
        assertTrue(response.body().contains("QA-инженер"), "Должна быть V2");
    }

    @Test
    @Disabled("Ждём проверку X-Role в VacancyController (сейчас контроллер не проверяет роль)")
    void missingRoleReturns400() throws Exception {
        var response = get("/api/vacancies", null, null);
        assertEquals(400, response.statusCode());
    }

    @Test
    @Disabled("Ждём проверку X-Company-Id в VacancyController")
    void unknownCompanyReturns404() throws Exception {
        var response = get("/api/vacancies", "company", "C999");
        assertEquals(404, response.statusCode());
    }
}