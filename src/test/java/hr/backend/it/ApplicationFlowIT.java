package hr.backend.it;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ApplicationFlowIT extends BaseIT {

    @Test
    void propose_k1_on_v1_returns201() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVac1"));
        long candidateId = createCandidate(unique("FlowCand1"));

        var response = post("/api/vacancies/" + vacancyId + "/applications", "recruiter", null,
                "{\"candidateId\":" + candidateId + "}");
        assertEquals(201, response.statusCode());
        var json = MAPPER.readTree(response.body());
        assertTrue(json.get("applicationId").asLong() > 0);
        assertEquals(vacancyId, json.get("vacancyId").asLong());
        assertEquals(candidateId, json.get("candidateId").asLong());
        assertEquals("proposed", json.get("status").asText());
    }

    @Test
    void propose_duplicate_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacDup"));
        long candidateId = createCandidate(unique("FlowCandDup"));

        var first = post("/api/vacancies/" + vacancyId + "/applications", "recruiter", null,
                "{\"candidateId\":" + candidateId + "}");
        assertEquals(201, first.statusCode());

        var second = post("/api/vacancies/" + vacancyId + "/applications", "recruiter", null,
                "{\"candidateId\":" + candidateId + "}");
        assertEquals(409, second.statusCode());
    }

    @Test
    void propose_companyForbidden_returns403() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacForbidden"));
        long candidateId = createCandidate(unique("FlowCandForbidden"));

        var response = post("/api/vacancies/" + vacancyId + "/applications", "company", "C1",
                "{\"candidateId\":" + candidateId + "}");
        assertEquals(403, response.statusCode());
    }

    @Test
    void propose_unknownVacancy_returns404() throws Exception {
        long candidateId = createCandidate(unique("FlowCandUnknownVac"));
        var response = post("/api/vacancies/999999/applications", "recruiter", null,
                "{\"candidateId\":" + candidateId + "}");
        assertEquals(404, response.statusCode());
    }

    @Test
    void propose_unknownCandidate_returns404() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacUnknownCand"));
        var response = post("/api/vacancies/" + vacancyId + "/applications", "recruiter", null,
                "{\"candidateId\":999999}");
        assertEquals(404, response.statusCode());
    }

    @Test
    void propose_missingCandidateId_returns400() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacMissingCand"));
        var response = post("/api/vacancies/" + vacancyId + "/applications", "recruiter", null, "{}");
        assertEquals(400, response.statusCode());
    }

    @Test
    void accept_by_owner_returns200() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacAccept"));
        long candidateId = createCandidate(unique("FlowCandAccept"));
        long appId = propose(vacancyId, candidateId);

        var response = post("/api/applications/" + appId + "/accept", "company", "C1", "");
        assertEquals(200, response.statusCode());
        var json = MAPPER.readTree(response.body());
        assertEquals("accepted", json.get("status").asText());
    }

    @Test
    void accept_alreadyAccepted_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacAcceptDup"));
        long candidateId = createCandidate(unique("FlowCandAcceptDup"));
        long appId = propose(vacancyId, candidateId);

        var first = post("/api/applications/" + appId + "/accept", "company", "C1", "");
        assertEquals(200, first.statusCode());

        var second = post("/api/applications/" + appId + "/accept", "company", "C1", "");
        assertEquals(409, second.statusCode());
    }

    @Test
    void accept_recruiterForbidden_returns403() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacAcceptRec"));
        long candidateId = createCandidate(unique("FlowCandAcceptRec"));
        long appId = propose(vacancyId, candidateId);

        var response = post("/api/applications/" + appId + "/accept", "recruiter", null, "");
        assertEquals(403, response.statusCode());
    }

    @Test
    void accept_anotherCompanyForbidden_returns403() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacAcceptForeign"));
        long candidateId = createCandidate(unique("FlowCandAcceptForeign"));
        long appId = propose(vacancyId, candidateId);

        var response = post("/api/applications/" + appId + "/accept", "company", "C2", "");
        assertEquals(403, response.statusCode());
    }

    @Test
    void reject_withReason_returns200() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacReject"));
        long candidateId = createCandidate(unique("FlowCandReject"));
        long appId = propose(vacancyId, candidateId);

        var response = post("/api/applications/" + appId + "/reject", "company", "C1",
                "{\"reason\":\"Не подходит по опыту\"}");
        assertEquals(200, response.statusCode());
        var json = MAPPER.readTree(response.body());
        assertEquals("rejected", json.get("status").asText());
    }

    @Test
    void reject_withoutReason_returns400() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacRejectNoReason"));
        long candidateId = createCandidate(unique("FlowCandRejectNoReason"));
        long appId = propose(vacancyId, candidateId);

        var response = post("/api/applications/" + appId + "/reject", "company", "C1", "{}");
        assertEquals(400, response.statusCode());
    }

    @Test
    void reject_alreadyRejected_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacRejectDup"));
        long candidateId = createCandidate(unique("FlowCandRejectDup"));
        long appId = propose(vacancyId, candidateId);

        var first = post("/api/applications/" + appId + "/reject", "company", "C1",
                "{\"reason\":\"Причина\"}");
        assertEquals(200, first.statusCode());

        var second = post("/api/applications/" + appId + "/reject", "company", "C1",
                "{\"reason\":\"Повторно\"}");
        assertEquals(409, second.statusCode());
    }

    @Test
    void confirmOffer_fromProposed_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacOfferFromProposed"));
        long candidateId = createCandidate(unique("FlowCandOfferFromProposed"));
        long appId = propose(vacancyId, candidateId);

        var response = post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        assertEquals(409, response.statusCode());
    }

    @Test
    void start_fromProposed_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacStartFromProposed"));
        long candidateId = createCandidate(unique("FlowCandStartFromProposed"));
        long appId = propose(vacancyId, candidateId);

        var response = post("/api/applications/" + appId + "/start", "recruiter", null, "");
        assertEquals(409, response.statusCode());
    }

    @Test
    void history_containsProposeAndAccept() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacHistory"));
        long candidateId = createCandidate(unique("FlowCandHistory"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");

        var response = get("/api/applications/" + appId + "/history", "recruiter", null);
        assertEquals(200, response.statusCode());
        var arr = MAPPER.readTree(response.body());
        assertTrue(arr.size() >= 2);

        assertEquals("proposed", arr.get(0).get("toStatus").asText());
        assertTrue(arr.get(0).get("fromStatus").isNull());
        assertEquals("recruiter", arr.get(0).get("changedByRole").asText());

        var last = arr.get(arr.size() - 1);
        assertEquals("accepted", last.get("toStatus").asText());
        assertEquals("company", last.get("changedByRole").asText());
    }

    @Test
    void history_containsRejectReason() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacHistoryReject"));
        long candidateId = createCandidate(unique("FlowCandHistoryReject"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/reject", "company", "C1",
                "{\"reason\":\"Не подходит по опыту\"}");

        var response = get("/api/applications/" + appId + "/history", "recruiter", null);
        assertEquals(200, response.statusCode());
        var arr = MAPPER.readTree(response.body());
        assertTrue(arr.size() >= 2);

        var last = arr.get(arr.size() - 1);
        assertEquals("rejected", last.get("toStatus").asText());
        assertEquals("company", last.get("changedByRole").asText());
        assertEquals("Не подходит по опыту", last.get("reason").asText());
    }

    @Test
    void history_companySeesOwn_returns200() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacHistoryOwn"));
        long candidateId = createCandidate(unique("FlowCandHistoryOwn"));
        long appId = propose(vacancyId, candidateId);

        var response = get("/api/applications/" + appId + "/history", "company", "C1");
        assertEquals(200, response.statusCode());
    }

    @Test
    void history_companyCannotSeeAnother_returns403() throws Exception {
        long vacancyId = createVacancy("C1", unique("FlowVacHistoryForeign"));
        long candidateId = createCandidate(unique("FlowCandHistoryForeign"));
        long appId = propose(vacancyId, candidateId);

        var response = get("/api/applications/" + appId + "/history", "company", "C2");
        assertEquals(403, response.statusCode());
    }

    @Test
    void history_unknownApplication_returns404() throws Exception {
        var response = get("/api/applications/999999/history", "recruiter", null);
        assertEquals(404, response.statusCode());
    }
}