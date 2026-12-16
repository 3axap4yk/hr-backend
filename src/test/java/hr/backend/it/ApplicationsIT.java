package hr.backend.it;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Сценарии 3–8 ТЗ через API. Требует: docker compose up -d + запущенное приложение,
 * БД в исходном состоянии сида (или пересоздана: docker compose down -v && up -d).
 * Запуск: mvn test -Dtest=ApplicationsIT
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApplicationsIT extends BaseIT {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    @Order(1)
    void proposeRejectAndInvalidTransition() throws Exception {
        // Сценарий 3: рекрутер предлагает K1 на V1
        var propose = post("/api/vacancies/1/applications", "recruiter", null, "{\"candidateId\":1}");
        assertEquals(201, propose.statusCode(), propose.body());
        long appId = MAPPER.readTree(propose.body()).get("applicationId").asLong();

        // Компания C1 видит кандидатуру в карточке V1
        var card = get("/api/vacancies/1", "company", "C1");
        assertEquals(200, card.statusCode());
        assertTrue(card.body().contains("\"applicationId\":" + appId));

        // Сценарий 5: подтвердить офер напрямую из proposed — 409, статус не меняется
        var badOffer = post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "{}");
        assertEquals(409, badOffer.statusCode());

        // Сценарий 4: отклонение с пустой причиной — 400
        var emptyReject = post("/api/applications/" + appId + "/reject", "company", "C1", "{\"reason\":\"  \"}");
        assertEquals(400, emptyReject.statusCode());

        // Сценарий 4: отклонение с причиной — 200, причина в истории
        var reject = post("/api/applications/" + appId + "/reject", "company", "C1",
                "{\"reason\":\"Не подходит по опыту\"}");
        assertEquals(200, reject.statusCode(), reject.body());
        assertEquals("rejected", MAPPER.readTree(reject.body()).get("status").asText());

        var history = get("/api/applications/" + appId + "/history", "company", "C1");
        assertEquals(200, history.statusCode());
        JsonNode hist = MAPPER.readTree(history.body());
        boolean hasReject = false;
        for (JsonNode node : hist) {
            if ("rejected".equals(node.get("toStatus").asText())) {
                hasReject = true;
                assertEquals("Не подходит по опыту", node.get("reason").asText());
            }
        }
        assertTrue(hasReject, "В истории должен быть переход в rejected");
    }

    @Test
    @Order(2)
    void acceptConfirmChecklistStartClose() throws Exception {
        // Новая пара: K2 на V1 (K1 уже отклонён, но пара K2/V1 свободна)
        var propose = post("/api/vacancies/1/applications", "recruiter", null, "{\"candidateId\":2}");
        assertEquals(201, propose.statusCode(), propose.body());
        long appId = MAPPER.readTree(propose.body()).get("applicationId").asLong();

        // Повторное предложение той же пары — 409
        var duplicate = post("/api/vacancies/1/applications", "recruiter", null, "{\"candidateId\":2}");
        assertEquals(409, duplicate.statusCode());

        // accepted
        var accept = post("/api/applications/" + appId + "/accept", "company", "C1", "{}");
        assertEquals(200, accept.statusCode(), accept.body());
        assertEquals("accepted", MAPPER.readTree(accept.body()).get("status").asText());

        // offer_confirmed — создаются 4 пункта чек-листа
        var offer = post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "{}");
        assertEquals(200, offer.statusCode(), offer.body());
        assertEquals("offer_confirmed", MAPPER.readTree(offer.body()).get("status").asText());

        // Повторное подтверждение — 409, ничего не меняется
        var repeatOffer = post("/api/applications/" + appId + "/confirm-offer", "company", "C1", "{}");
        assertEquals(409, repeatOffer.statusCode());

        // Сценарий 7: чек-лист — 4 пункта
        var checklist = get("/api/applications/" + appId + "/checklist", "recruiter", null);
        assertEquals(200, checklist.statusCode(), checklist.body());
        JsonNode items = MAPPER.readTree(checklist.body());
        assertEquals(4, items.size());
        long itemId = items.get(0).get("itemId").asLong();
        assertFalse(items.get(0).get("completed").asBoolean());

        // Отметка пункта и повтор — оба 200, completed=true
        var complete = post("/api/applications/" + appId + "/checklist/" + itemId + "/complete",
                "recruiter", null, "{}");
        assertEquals(200, complete.statusCode(), complete.body());
        assertTrue(MAPPER.readTree(complete.body()).get("completed").asBoolean());
        var completeAgain = post("/api/applications/" + appId + "/checklist/" + itemId + "/complete",
                "recruiter", null, "{}");
        assertEquals(200, completeAgain.statusCode());

        // Чужой пункт (itemId другой кандидатуры) — 404
        var foreign = post("/api/applications/" + appId + "/checklist/999999/complete",
                "recruiter", null, "{}");
        assertEquals(404, foreign.statusCode());

        // Сценарий 8: выход на работу
        var start = post("/api/applications/" + appId + "/start", "recruiter", null, "{}");
        assertEquals(200, start.statusCode(), start.body());
        assertEquals("started", MAPPER.readTree(start.body()).get("status").asText());

        // Закрытие V1
        var close = post("/api/vacancies/1/close", "recruiter", null, "{}");
        assertEquals(200, close.statusCode(), close.body());
        assertEquals("closed", MAPPER.readTree(close.body()).get("status").asText());

        // После закрытия новое предложение — 409
        var proposeAfterClose = post("/api/vacancies/1/applications", "recruiter", null, "{\"candidateId\":3}");
        assertEquals(409, proposeAfterClose.statusCode());

        // Чек-лист остаётся доступным после закрытия
        var checklistAfterClose = get("/api/applications/" + appId + "/checklist", "recruiter", null);
        assertEquals(200, checklistAfterClose.statusCode());
    }

    @Test
    @Order(3)
    void analyticsSummary() throws Exception {
        var recruiter = get("/api/analytics/summary", "recruiter", null);
        assertEquals(200, recruiter.statusCode(), recruiter.body());
        JsonNode tree = MAPPER.readTree(recruiter.body());
        assertTrue(tree.get("vacancies").has("open"));
        assertTrue(tree.get("vacancies").has("closed"));
        for (String s : new String[]{"proposed", "accepted", "rejected", "offer_confirmed", "started"}) {
            assertTrue(tree.get("applications").has(s), "нет статуса " + s);
        }

        var company = get("/api/analytics/summary", "company", "C1");
        assertEquals(200, company.statusCode(), company.body());
    }
}