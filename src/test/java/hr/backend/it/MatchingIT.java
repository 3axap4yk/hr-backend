package hr.backend.it;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MatchingIT extends BaseIT {

    @Test
    void matchingV1_returnsK1_K2_K3_inOrder() throws Exception {
        var response = get("/api/vacancies/1/matches", "recruiter", null);
        assertEquals(200, response.statusCode());
        var matches = MAPPER.readTree(response.body()).get("matches");

        // ищем K1, K2, K3 по candidateId (не по size — новые кандидаты не сломают)
        var ids = new java.util.ArrayList<Long>();
        for (var m : matches) {
            ids.add(m.get("candidateId").asLong());
        }

        // K1=3, K2=2, K3=0 — порядок K1, K2, K3
        int i1 = ids.indexOf(1L);
        int i2 = ids.indexOf(2L);
        int i3 = ids.indexOf(3L);
        assertTrue(i1 >= 0 && i2 >= 0 && i3 >= 0, "K1, K2, K3 должны быть в matches");
        assertTrue(i1 < i2 && i2 < i3, "порядок: K1, K2, K3");

        assertEquals(3, matches.get(i1).get("totalScore").asInt());
        assertEquals(2, matches.get(i2).get("totalScore").asInt());
        assertEquals(0, matches.get(i3).get("totalScore").asInt());
    }

    @Test
    void matchingV2_returnsK1_K3_K2_inOrder() throws Exception {
        var response = get("/api/vacancies/2/matches", "recruiter", null);
        assertEquals(200, response.statusCode());
        var matches = MAPPER.readTree(response.body()).get("matches");

        var ids = new java.util.ArrayList<Long>();
        for (var m : matches) {
            ids.add(m.get("candidateId").asLong());
        }

        int i1 = ids.indexOf(1L);
        int i3 = ids.indexOf(3L);
        int i2 = ids.indexOf(2L);
        assertTrue(i1 < i3 && i3 < i2, "порядок: K1, K3, K2");

        assertEquals(1, matches.get(i1).get("totalScore").asInt());
        assertEquals(1, matches.get(i3).get("totalScore").asInt());
        assertEquals(0, matches.get(i2).get("totalScore").asInt());
    }

    @Test
    void matchingV1_companyForbidden() throws Exception {
        var response = get("/api/vacancies/1/matches", "company", "C1");
        assertEquals(403, response.statusCode());
    }

    @Test
    void matching_unknownVacancy_returns404() throws Exception {
        var response = get("/api/vacancies/999/matches", "recruiter", null);
        assertEquals(404, response.statusCode());
    }
}