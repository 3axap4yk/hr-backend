package hr.backend.it;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CandidatesListIT extends BaseIT {

    @Test
    void recruiterSeesAllCandidates() throws Exception {
        var response = get("/api/candidates", "recruiter", null);
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Иван"));
        assertTrue(response.body().contains("Анна"));
        assertTrue(response.body().contains("Олег"));
    }
}
