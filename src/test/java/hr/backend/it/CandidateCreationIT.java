package hr.backend.it;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CandidateCreationIT extends BaseIT {

    @Test
    void recruiterCreatesCandidate_returns201_withCandidateId() throws Exception {
        var body = """
                {"name":"Test Candidate","specialization":"Java",
                 "experienceYears":4,"salaryExpectation":180000}
                """;
        var response = post("/api/candidates", "recruiter", null, body);

        assertEquals(201, response.statusCode());
        var json = MAPPER.readTree(response.body());
        assertTrue(json.get("candidateId").asLong() > 0);
        assertEquals("Test Candidate", json.get("name").asText());
        assertEquals("Java", json.get("specialization").asText());
    }

    @Test
    void companyCannotCreateCandidate_returns403() throws Exception {
        var body = """
                {"name":"X","specialization":"Java","experienceYears":1,"salaryExpectation":100000}
                """;
        var response = post("/api/candidates", "company", "C1", body);
        assertEquals(403, response.statusCode());
    }

    @Test
    void invalidFields_return400() throws Exception {
        var r1 = post("/api/candidates", "recruiter", null,
                "{\"name\":\"\",\"specialization\":\"Java\",\"experienceYears\":1,\"salaryExpectation\":100000}");
        assertEquals(400, r1.statusCode());

        var r2 = post("/api/candidates", "recruiter", null,
                "{\"name\":\"X\",\"specialization\":\"\",\"experienceYears\":1,\"salaryExpectation\":100000}");
        assertEquals(400, r2.statusCode());

        var r3 = post("/api/candidates", "recruiter", null,
                "{\"name\":\"X\",\"specialization\":\"Java\",\"experienceYears\":-1,\"salaryExpectation\":100000}");
        assertEquals(400, r3.statusCode());

        var r4 = post("/api/candidates", "recruiter", null,
                "{\"name\":\"X\",\"specialization\":\"Java\",\"experienceYears\":1,\"salaryExpectation\":0}");
        assertEquals(400, r4.statusCode());
    }
}