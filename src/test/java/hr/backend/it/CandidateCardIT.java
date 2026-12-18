package hr.backend.it;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CandidateCardIT extends BaseIT {

    @Test
    void recruiterSeesCandidateCard() throws Exception {
        long id = createCandidate(unique("Recruiter"));
        var response = get("/api/candidates/" + id, "recruiter", null);
        assertEquals(200, response.statusCode());
        var json = MAPPER.readTree(response.body());
        assertEquals(id, json.get("candidateId").asLong());
    }

    @Test
    void companyCannotSeeCandidateNotProposed_returns403() throws Exception {
        long candidateId = createCandidate(unique("NotProposed"));
        // кандидат не предложен ни на одну вакансию → C1 не видит
        var response = get("/api/candidates/" + candidateId, "company", "C1");
        assertEquals(403, response.statusCode());
    }

    @Test
    void companySeesCandidateAfterProposal_returns200() throws Exception {
        long candidateId = createCandidate(unique("Proposed"));
        long vacancyId = createVacancy("C1", unique("VacancyForProposal"));
        propose(vacancyId, candidateId);

        var response = get("/api/candidates/" + candidateId, "company", "C1");
        assertEquals(200, response.statusCode());
    }

    @Test
    void companyCannotSeeCandidateProposedToAnotherCompany_returns403() throws Exception {
        long candidateId = createCandidate(unique("OtherCompany"));
        long vacancyId = createVacancy("C1", unique("OtherCompanyVac"));
        propose(vacancyId, candidateId);

        var response = get("/api/candidates/" + candidateId, "company", "C2");
        assertEquals(403, response.statusCode());
    }

    @Test
    void unknownCandidate_returns404() throws Exception {
        var response = get("/api/candidates/999999", "recruiter", null);
        assertEquals(404, response.statusCode());
    }
}