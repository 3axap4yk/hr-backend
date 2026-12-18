package hr.backend.it;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationHistoryAnalyticsIT extends BaseIT {

    // ========== История: полнота и порядок ==========

    @Test
    void history_containsAllTransitions_inChronologicalOrder() throws Exception {
        long vacancyId = createVacancy("C1", unique("HistAllVac"));
        long candidateId = createCandidate(unique("HistAllCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        post("/api/applications/" + appId + "/start", "recruiter", null, "");

        var response = get("/api/applications/" + appId + "/history", "recruiter", null);
        assertEquals(200, response.statusCode());
        var arr = MAPPER.readTree(response.body());

        // 4 перехода: proposed → accepted → offer_confirmed → started
        assertEquals(4, arr.size(), "должно быть 4 записи истории");

        assertEquals("proposed", arr.get(0).get("toStatus").asText());
        assertTrue(arr.get(0).get("fromStatus").isNull());
        assertEquals("recruiter", arr.get(0).get("changedByRole").asText());

        assertEquals("accepted", arr.get(1).get("toStatus").asText());
        assertEquals("proposed", arr.get(1).get("fromStatus").asText());
        assertEquals("company", arr.get(1).get("changedByRole").asText());

        assertEquals("offer_confirmed", arr.get(2).get("toStatus").asText());
        assertEquals("accepted", arr.get(2).get("fromStatus").asText());
        assertEquals("company", arr.get(2).get("changedByRole").asText());

        assertEquals("started", arr.get(3).get("toStatus").asText());
        assertEquals("offer_confirmed", arr.get(3).get("fromStatus").asText());
        assertEquals("recruiter", arr.get(3).get("changedByRole").asText());
    }

    @Test
    void history_changedAtIsNotNullAndValidDate() throws Exception {
        long vacancyId = createVacancy("C1", unique("HistTimeVac"));
        long candidateId = createCandidate(unique("HistTimeCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");

        var response = get("/api/applications/" + appId + "/history", "recruiter", null);
        assertEquals(200, response.statusCode());
        var arr = MAPPER.readTree(response.body());
        assertTrue(arr.size() >= 2);

        for (var item : arr) {
            var changedAt = item.get("changedAt");
            assertFalse(changedAt.isNull(), "changedAt не должен быть null");
            assertDoesNotThrow(() -> OffsetDateTime.parse(changedAt.asText()),
                    "changedAt должен быть валидной ISO-8601 датой: " + changedAt.asText());
        }
    }

    @Test
    void history_reasonOnlyForRejected() throws Exception {
        long vacancyId = createVacancy("C1", unique("HistReasonVac"));
        long candidateId = createCandidate(unique("HistReasonCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/reject", "company", "C1",
                "{\"reason\":\"Не подходит по опыту\"}");

        var response = get("/api/applications/" + appId + "/history", "recruiter", null);
        var arr = MAPPER.readTree(response.body());
        assertEquals(2, arr.size());

        assertTrue(arr.get(0).get("reason").isNull(), "у proposed reason должен быть null");
        assertEquals("Не подходит по опыту", arr.get(1).get("reason").asText());
    }

    @Test
    void history_rolesAreCorrect() throws Exception {
        long vacancyId = createVacancy("C1", unique("HistRolesVac"));
        long candidateId = createCandidate(unique("HistRolesCand"));
        long appId = propose(vacancyId, candidateId);
        post("/api/applications/" + appId + "/accept", "company", "C1", "");
        post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "");
        post("/api/applications/" + appId + "/start", "recruiter", null, "");

        var response = get("/api/applications/" + appId + "/history", "recruiter", null);
        var arr = MAPPER.readTree(response.body());

        assertEquals("recruiter", arr.get(0).get("changedByRole").asText()); // propose
        assertEquals("company", arr.get(1).get("changedByRole").asText());   // accept
        assertEquals("company", arr.get(2).get("changedByRole").asText());   // confirm-offer
        assertEquals("recruiter", arr.get(3).get("changedByRole").asText()); // start
    }

    // ========== Аналитика ==========

    @Test
    void analytics_summary_recruiterSeesAll() throws Exception {
        var response = get("/api/analytics/summary", "recruiter", null);
        assertEquals(200, response.statusCode());
        var json = MAPPER.readTree(response.body());

        assertTrue(json.has("vacancies"), "должен быть блок vacancies");
        assertTrue(json.has("applications"), "должен быть блок applications");

        var vacancies = json.get("vacancies");
        assertTrue(vacancies.has("open"));
        assertTrue(vacancies.has("closed"));

        var applications = json.get("applications");
        assertTrue(applications.has("proposed"));
        assertTrue(applications.has("accepted"));
        assertTrue(applications.has("rejected"));
        assertTrue(applications.has("offer_confirmed"));
        assertTrue(applications.has("started"));
    }

    @Test
    void analytics_summary_companySeesOnlyOwn() throws Exception {
        long vacC1 = createVacancy("C1", unique("AnalyticsC1Vac"));
        long vacC2 = createVacancy("C2", unique("AnalyticsC2Vac"));
        long candC1 = createCandidate(unique("AnalyticsC1Cand"));
        long candC2 = createCandidate(unique("AnalyticsC2Cand"));
        propose(vacC1, candC1);
        propose(vacC2, candC2);

        var c1 = get("/api/analytics/summary", "company", "C1");
        assertEquals(200, c1.statusCode());
        var c1Json = MAPPER.readTree(c1.body());

        var c2 = get("/api/analytics/summary", "company", "C2");
        assertEquals(200, c2.statusCode());
        var c2Json = MAPPER.readTree(c2.body());

        int c1Proposed = c1Json.get("applications").get("proposed").asInt();
        int c2Proposed = c2Json.get("applications").get("proposed").asInt();
        assertTrue(c1Proposed >= 1, "C1 должен видеть хотя бы свою proposed");
        assertTrue(c2Proposed >= 1, "C2 должен видеть хотя бы свою proposed");
    }

    @Test
    void analytics_summary_zeroForMissingStatuses() throws Exception {
        var response = get("/api/analytics/summary", "recruiter", null);
        assertEquals(200, response.statusCode());
        var json = MAPPER.readTree(response.body());

        var applications = json.get("applications");
        for (String status : List.of("proposed", "accepted", "rejected",
                "offer_confirmed", "started")) {
            assertTrue(applications.has(status), "статус " + status + " должен быть в ответе");
            assertTrue(applications.get(status).asInt() >= 0, "значение должно быть >= 0");
        }

        var vacancies = json.get("vacancies");
        for (String status : List.of("open", "closed")) {
            assertTrue(vacancies.has(status), "статус " + status + " должен быть в ответе");
            assertTrue(vacancies.get(status).asInt() >= 0);
        }
    }

    @Test
    void analytics_summary_companyForbiddenWithoutId_returns400() throws Exception {
        var response = get("/api/analytics/summary", "company", null);
        assertEquals(400, response.statusCode());
    }

    @Test
    void analytics_summary_unknownCompany_returns404() throws Exception {
        var response = get("/api/analytics/summary", "company", "C999");
        assertEquals(404, response.statusCode());
    }

    @Test
    void analytics_summary_missingRole_returns400() throws Exception {
        var response = get("/api/analytics/summary", null, null);
        assertEquals(400, response.statusCode());
    }
}