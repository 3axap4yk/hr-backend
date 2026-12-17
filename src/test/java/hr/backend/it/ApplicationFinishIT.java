package hr.backend.it;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ApplicationFinishIT extends BaseIT {

    // ========== Сценарий 8: выход на работу ==========

    @Test
    void start_fromOfferConfirmed_returns200() throws Exception {
        long vacancyId = createVacancy("C1", unique("StartVac"));
        long candidateId = createCandidate(unique("StartCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");

        var start = post("/api/applications/" + appId + "/start", "recruiter", null, "");
        assertEquals(200, start.statusCode());
        var json = MAPPER.readTree(start.body());
        assertEquals("started", json.get("status").asText());
    }

    @Test
    void start_fromProposed_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("StartFromProposedVac"));
        long candidateId = createCandidate(unique("StartFromProposedCand"));
        long appId = propose(vacancyId, candidateId);

        var start = post("/api/applications/" + appId + "/start", "recruiter", null, "");
        assertEquals(409, start.statusCode());
    }

    @Test
    void start_fromAccepted_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("StartFromAcceptedVac"));
        long candidateId = createCandidate(unique("StartFromAcceptedCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");

        var start = post("/api/applications/" + appId + "/start", "recruiter", null, "");
        assertEquals(409, start.statusCode());
    }

    @Test
    void start_companyForbidden_returns403() throws Exception {
        long vacancyId = createVacancy("C1", unique("StartCompanyVac"));
        long candidateId = createCandidate(unique("StartCompanyCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");

        var start = post("/api/applications/" + appId + "/start", "company", "C1", "");
        assertEquals(403, start.statusCode());
    }

    // ========== Сценарий 9: закрытие вакансии ==========

    @Test
    void close_withStartedApplication_returns200() throws Exception {
        long vacancyId = createVacancy("C1", unique("CloseVac"));
        long candidateId = createCandidate(unique("CloseCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        post("/api/applications/" + appId + "/start", "recruiter", null, "");

        var close = post("/api/vacancies/" + vacancyId + "/close", "recruiter", null, "");
        assertEquals(200, close.statusCode());
        var json = MAPPER.readTree(close.body());
        assertEquals(vacancyId, json.get("vacancyId").asLong());
        assertEquals("closed", json.get("status").asText());
    }

    @Test
    void close_withoutStarted_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("CloseNoStartedVac"));
        long candidateId = createCandidate(unique("CloseNoStartedCand"));
        long appId = propose(vacancyId, candidateId);
        // только proposed — нет started

        var close = post("/api/vacancies/" + vacancyId + "/close", "recruiter", null, "");
        assertEquals(409, close.statusCode());
    }

    @Test
    void close_alreadyClosed_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("CloseTwiceVac"));
        long candidateId = createCandidate(unique("CloseTwiceCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        post("/api/applications/" + appId + "/start", "recruiter", null, "");

        var first = post("/api/vacancies/" + vacancyId + "/close", "recruiter", null, "");
        assertEquals(200, first.statusCode());

        var second = post("/api/vacancies/" + vacancyId + "/close", "recruiter", null, "");
        assertEquals(409, second.statusCode());
    }

    @Test
    void close_companyForbidden_returns403() throws Exception {
        long vacancyId = createVacancy("C1", unique("CloseCompanyVac"));
        long candidateId = createCandidate(unique("CloseCompanyCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        post("/api/applications/" + appId + "/start", "recruiter", null, "");

        var close = post("/api/vacancies/" + vacancyId + "/close", "company", "C1", "");
        assertEquals(403, close.statusCode());
    }

    // ========== После закрытия: запреты ==========

    @Test
    void afterClose_proposeNewCandidate_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("AfterCloseProposeVac"));
        long candidateId = createCandidate(unique("AfterCloseProposeCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        post("/api/applications/" + appId + "/start", "recruiter", null, "");
        post("/api/vacancies/" + vacancyId + "/close", "recruiter", null, "");

        // новое предложение на закрытую вакансию
        long newCandId = createCandidate(unique("AfterCloseNewCand"));
        var proposeNew = post("/api/vacancies/" + vacancyId + "/applications", "recruiter", null,
                "{\"candidateId\":" + newCandId + "}");
        assertEquals(409, proposeNew.statusCode());
    }

    @Test
    void afterClose_acceptExistingApplication_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("AfterCloseAcceptVac"));
        long cand1 = createCandidate(unique("AfterCloseAcceptCand1"));
        long app1 = propose(vacancyId, cand1);
        post("/api/applications/" + app1 + "/accept", "company", "C1", "");
        post("/api/applications/" + app1 + "/confirm-offer", "company", "C1", "");
        post("/api/applications/" + app1 + "/start", "recruiter", null, "");

        // вторая кандидатура (proposed) — до закрытия
        long cand2 = createCandidate(unique("AfterCloseAcceptCand2"));
        long app2 = propose(vacancyId, cand2);

        // закрываем
        post("/api/vacancies/" + vacancyId + "/close", "recruiter", null, "");

        // пытаемся принять вторую кандидатуру после закрытия
        var accept = post("/api/applications/" + app2 + "/accept", "company", "C1", "");
        assertEquals(409, accept.statusCode());
    }

    @Test
    void afterClose_checklistStillWorks_returns200() throws Exception {
        long vacancyId = createVacancy("C1", unique("AfterCloseChecklistVac"));
        long candidateId = createCandidate(unique("AfterCloseChecklistCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        post("/api/applications/" + appId + "/start", "recruiter", null, "");
        post("/api/vacancies/" + vacancyId + "/close", "recruiter", null, "");

        // чек-лист — работает
        var checklist = get("/api/applications/" + appId + "/checklist", "recruiter", null);
        assertEquals(200, checklist.statusCode());
        var items = MAPPER.readTree(checklist.body());
        assertEquals(4, items.size());

        // отметка пункта — работает
        long itemId = items.get(0).get("itemId").asLong();
        var complete = post("/api/applications/" + appId + "/checklist/" + itemId + "/complete",
                "recruiter", null, "");
        assertEquals(200, complete.statusCode());
        assertTrue(MAPPER.readTree(complete.body()).get("completed").asBoolean());
    }

    @Test
    void afterClose_startExistingApplication_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("AfterCloseStartVac"));
        long cand1 = createCandidate(unique("AfterCloseStartCand1"));
        long app1 = propose(vacancyId, cand1);
        post("/api/applications/" + app1 + "/accept", "company", "C1", "");
        post("/api/applications/" + app1 + "/confirm-offer", "company", "C1", "");
        post("/api/applications/" + app1 + "/start", "recruiter", null, "");

        // вторая кандидатура в offer_confirmed
        long cand2 = createCandidate(unique("AfterCloseStartCand2"));
        long app2 = propose(vacancyId, cand2);
        post("/api/applications/" + app2 + "/accept", "company", "C1", "");
        post("/api/applications/" + app2 + "/confirm-offer", "company", "C1", "");

        // закрываем
        post("/api/vacancies/" + vacancyId + "/close", "recruiter", null, "");

        // пытаемся start после закрытия
        var start = post("/api/applications/" + app2 + "/start", "recruiter", null, "");
        assertEquals(409, start.statusCode());
    }
}