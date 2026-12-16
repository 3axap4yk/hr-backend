package hr.backend.it;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MatchingIT extends BaseIT {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void matchingV1_returnsK1_K2_K3_withScores3_2_0() throws Exception {
        var response = get("/api/vacancies/1/matches", "recruiter", null);
        assertEquals(200, response.statusCode());
        var matches = MAPPER.readTree(response.body()).get("matches");
        assertEquals(3, matches.size());
        assertEquals(1, matches.get(0).get("candidateId").asLong());
        assertEquals(3, matches.get(0).get("totalScore").asInt());
        assertEquals(2, matches.get(1).get("candidateId").asLong());
        assertEquals(2, matches.get(1).get("totalScore").asInt());
        assertEquals(3, matches.get(2).get("candidateId").asLong());
        assertEquals(0, matches.get(2).get("totalScore").asInt());
        assertEquals("Опыт 4 года, требуется 3 года", matches.get(0).get("criteria").get("experience").get("explanation").asText());
        assertEquals("Ожидания 180000.00 не превышают бюджет 200000.00", matches.get(0).get("criteria").get("salary").get("explanation").asText());
        // Пояснения по всем трём критериям.
        for (int i = 0; i < matches.size(); i++) {
            var criteria = matches.get(i).get("criteria");
            assertEquals(3, criteria.size());
            assertFalse(criteria.get("specialization").get("explanation").asText().isBlank());
            assertFalse(criteria.get("experience").get("explanation").asText().isBlank());
            assertFalse(criteria.get("salary").get("explanation").asText().isBlank());
        }
    }

    @Test
    void matchingV2_returnsK1_K3_K2_withScores1_1_0() throws Exception {
        var response = get("/api/vacancies/2/matches", "recruiter", null);
        assertEquals(200, response.statusCode());
        var matches = MAPPER.readTree(response.body()).get("matches");
        assertEquals(3, matches.size());
        // V2: K1=1, K3=1, K2=0; при равном балле — по возрастанию candidateId → K1, K3, K2
        assertEquals(1, matches.get(0).get("candidateId").asLong());
        assertEquals(1, matches.get(0).get("totalScore").asInt());
        assertEquals(3, matches.get(1).get("candidateId").asLong());
        assertEquals(1, matches.get(1).get("totalScore").asInt());
        assertEquals(2, matches.get(2).get("candidateId").asLong());
        assertEquals(0, matches.get(2).get("totalScore").asInt());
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