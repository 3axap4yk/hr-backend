package hr.backend.it;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ApplicationOfferIT extends BaseIT {

    // ========== Сценарий 6: подтверждение офера ==========

    @Test
    void confirmOffer_fromAccepted_returns200_andCreates4ChecklistItems() throws Exception {
        long vacancyId = createVacancy("C1", unique("OfferVac"));
        long candidateId = createCandidate(unique("OfferCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");

        var confirm = post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        assertEquals(200, confirm.statusCode());
        var json = MAPPER.readTree(confirm.body());
        assertEquals("offer_confirmed", json.get("status").asText());

        // чек-лист: ровно 4 пункта
        var checklist = get("/api/applications/" + appId + "/checklist", "recruiter", null);
        assertEquals(200, checklist.statusCode());
        var items = MAPPER.readTree(checklist.body());
        assertEquals(4, items.size(), "должно быть ровно 4 пункта чек-листа");

        // все пункты completed=false
        for (var item : items) {
            assertFalse(item.get("completed").asBoolean(), "пункт должен быть невыполнен");
            assertFalse(item.get("itemName").asText().isBlank());
        }
    }

    @Test
    void confirmOffer_twice_returns409_andDoesNotDuplicateChecklist() throws Exception {
        long vacancyId = createVacancy("C1", unique("OfferTwiceVac"));
        long candidateId = createCandidate(unique("OfferTwiceCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");

        var first = post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        assertEquals(200, first.statusCode());

        var second = post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        assertEquals(409, second.statusCode());

        // чек-лист — по-прежнему 4 пункта (не 8)
        var checklist = get("/api/applications/" + appId + "/checklist", "recruiter", null);
        assertEquals(200, checklist.statusCode());
        assertEquals(4, MAPPER.readTree(checklist.body()).size());
    }

    // ========== Сценарий 7: чек-лист ==========

    @Test
    void getChecklist_beforeOffer_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("ChecklistNoOfferVac"));
        long candidateId = createCandidate(unique("ChecklistNoOfferCand"));
        long appId = propose(vacancyId, candidateId);
        // не подтверждаем офер

        var checklist = get("/api/applications/" + appId + "/checklist", "recruiter", null);
        assertEquals(409, checklist.statusCode());
    }

    @Test
    void getChecklist_companyForbidden_returns403() throws Exception {
        long vacancyId = createVacancy("C1", unique("ChecklistCompanyVac"));
        long candidateId = createCandidate(unique("ChecklistCompanyCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");

        var checklist = get("/api/applications/" + appId + "/checklist", "company", "C1");
        assertEquals(403, checklist.statusCode());
    }

    @Test
    void completeChecklistItem_returns200_andCompletedTrue() throws Exception {
        long vacancyId = createVacancy("C1", unique("ChecklistCompleteVac"));
        long candidateId = createCandidate(unique("ChecklistCompleteCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");

        // берём первый пункт
        var checklist = get("/api/applications/" + appId + "/checklist", "recruiter", null);
        long itemId = MAPPER.readTree(checklist.body()).get(0).get("itemId").asLong();

        var complete = post("/api/applications/" + appId + "/checklist/" + itemId + "/complete",
                "recruiter", null, "");
        assertEquals(200, complete.statusCode());
        var json = MAPPER.readTree(complete.body());
        assertEquals(itemId, json.get("itemId").asLong());
        assertTrue(json.get("completed").asBoolean());
    }

    @Test
    void completeChecklistItem_twice_returns200_andNoDuplicate() throws Exception {
        long vacancyId = createVacancy("C1", unique("ChecklistTwiceVac"));
        long candidateId = createCandidate(unique("ChecklistTwiceCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");

        var checklist = get("/api/applications/" + appId + "/checklist", "recruiter", null);
        long itemId = MAPPER.readTree(checklist.body()).get(0).get("itemId").asLong();

        var first = post("/api/applications/" + appId + "/checklist/" + itemId + "/complete",
                "recruiter", null, "");
        assertEquals(200, first.statusCode());

        var second = post("/api/applications/" + appId + "/checklist/" + itemId + "/complete",
                "recruiter", null, "");
        assertEquals(200, second.statusCode());

        // чек-лист — 4 пункта (не 5, не 8)
        var checklistAfter = get("/api/applications/" + appId + "/checklist", "recruiter", null);
        assertEquals(4, MAPPER.readTree(checklistAfter.body()).size());
    }

    @Test
    void completeChecklistItem_companyForbidden_returns403() throws Exception {
        long vacancyId = createVacancy("C1", unique("ChecklistCompleteCompanyVac"));
        long candidateId = createCandidate(unique("ChecklistCompleteCompanyCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");

        var checklist = get("/api/applications/" + appId + "/checklist", "recruiter", null);
        long itemId = MAPPER.readTree(checklist.body()).get(0).get("itemId").asLong();

        var complete = post("/api/applications/" + appId + "/checklist/" + itemId + "/complete",
                "company", "C1", "");
        assertEquals(403, complete.statusCode());
    }

    @Test
    void completeChecklistItem_foreignItem_returns404() throws Exception {
        // кандидатура 1 — своя, кандидатура 2 — чужая (другой кандидат)
        long vacancyId = createVacancy("C1", unique("ChecklistForeignVac"));
        long candidateId = createCandidate(unique("ChecklistForeignCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");

        // чужой itemId (999999) — не принадлежит этой кандидатуре
        var complete = post("/api/applications/" + appId + "/checklist/999999/complete",
                "recruiter", null, "");
        assertEquals(404, complete.statusCode());
    }

    @Test
    void completeChecklistItem_withoutChecklist_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("ChecklistNoOfferCompleteVac"));
        long candidateId = createCandidate(unique("ChecklistNoOfferCompleteCand"));
        long appId = propose(vacancyId, candidateId);
        // не подтверждаем офер → чек-листа нет

        var complete = post("/api/applications/" + appId + "/checklist/1/complete",
                "recruiter", null, "");
        assertEquals(409, complete.statusCode());
    }

    // ========== Сценарий 5: недопустимый переход ==========

    @Test
    void confirmOffer_fromProposed_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("OfferFromProposedVac"));
        long candidateId = createCandidate(unique("OfferFromProposedCand"));
        long appId = propose(vacancyId, candidateId);
        // не accept → confirm-offer сразу из proposed

        var confirm = post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        assertEquals(409, confirm.statusCode());
    }

    @Test
    void confirmOffer_fromRejected_returns409() throws Exception {
        long vacancyId = createVacancy("C1", unique("OfferFromRejectedVac"));
        long candidateId = createCandidate(unique("OfferFromRejectedCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/reject", "company", "C1",
                "{\"reason\":\"Не подходит\"}");

        var confirm = post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        assertEquals(409, confirm.statusCode());
    }

    @Test
    void confirmOffer_recruiterForbidden_returns403() throws Exception {
        long vacancyId = createVacancy("C1", unique("OfferRecruiterVac"));
        long candidateId = createCandidate(unique("OfferRecruiterCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");

        var confirm = post("/api/applications/" + appId + "/confirm-offer", "recruiter", null, "");
        assertEquals(403, confirm.statusCode());
    }

    @Test
    void confirmOffer_anotherCompanyForbidden_returns403() throws Exception {
        long vacancyId = createVacancy("C1", unique("OfferForeignCompanyVac"));
        long candidateId = createCandidate(unique("OfferForeignCompanyCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");

        // V1 принадлежит C1, C2 пытается подтвердить офер
        var confirm = post("/api/applications/" + appId + "/confirm-offer", "company", "C2", "");
        assertEquals(403, confirm.statusCode());
    }
}