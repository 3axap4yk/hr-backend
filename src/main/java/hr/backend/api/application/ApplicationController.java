package hr.backend.api.application;

import com.sun.net.httpserver.HttpExchange;
import hr.backend.api.common.JsonIO;
import hr.backend.api.common.Router;
import hr.backend.domain.Actor;
import hr.backend.domain.exception.BadRequestException;
import hr.backend.service.application.ApplicationService;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class ApplicationController {

    private final ApplicationService service = new ApplicationService();

    public void register(Router router) {
        router.add("POST", "/api/vacancies/{id}/applications", this::propose);
        router.add("GET", "/api/vacancies/{id}/applications.csv", this::vacancyApplicationsCsv);
        router.add("POST", "/api/applications/{id}/accept", this::accept);
        router.add("POST", "/api/applications/{id}/reject", this::reject);
        router.add("POST", "/api/applications/{id}/confirm-offer", this::confirmOffer);
        router.add("POST", "/api/applications/{id}/start", this::start);
        router.add("GET", "/api/applications/{id}/history", this::history);
        router.add("GET", "/api/applications/{id}/checklist", this::checklist);
        router.add("POST", "/api/applications/{id}/checklist/{itemId}/complete", this::completeChecklistItem);
    }

    private void propose(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long vacancyId = Router.idParam(params, "id");
        Map<String, Object> body = readJsonMap(exchange);
        Long candidateId = toLong(body.get("candidateId"));
        JsonIO.send(exchange, 201, service.propose(actor, vacancyId, candidateId));
    }

    private void vacancyApplicationsCsv(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long vacancyId = Router.idParam(params, "id");
        String csv = service.vacancyApplicationsCsv(actor, vacancyId);
        byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/csv; charset=utf-8");
        exchange.getResponseHeaders().set("Content-Disposition",
                "attachment; filename=\"vacancy-" + vacancyId + "-applications.csv\"");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void accept(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long id = Router.idParam(params, "id");
        JsonIO.send(exchange, 200, service.accept(actor, id));
    }

    private void reject(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long id = Router.idParam(params, "id");
        Map<String, Object> body = readJsonMap(exchange);
        String reason = body.get("reason") == null ? null : String.valueOf(body.get("reason"));
        JsonIO.send(exchange, 200, service.reject(actor, id, reason));
    }

    private void confirmOffer(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long id = Router.idParam(params, "id");
        JsonIO.send(exchange, 200, service.confirmOffer(actor, id));
    }

    private void start(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long id = Router.idParam(params, "id");
        JsonIO.send(exchange, 200, service.start(actor, id));
    }

    private void history(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long id = Router.idParam(params, "id");
        JsonIO.send(exchange, 200, service.history(actor, id));
    }

    private void checklist(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long id = Router.idParam(params, "id");
        JsonIO.send(exchange, 200, service.checklist(actor, id));
    }

    private void completeChecklistItem(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long id = Router.idParam(params, "id");
        long itemId = Router.idParam(params, "itemId");
        JsonIO.send(exchange, 200, service.completeChecklistItem(actor, id, itemId));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> readJsonMap(HttpExchange exchange) throws IOException {
        return JsonIO.readBody(exchange, Map.class);
    }

    private static Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number n) {
            if (n instanceof Double || n instanceof Float) {
                double d = n.doubleValue();
                if (d != Math.floor(d) || Double.isInfinite(d) || Double.isNaN(d)) {
                    throw new BadRequestException("Некорректный числовой идентификатор: " + value);
                }
            }
            return n.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            throw new BadRequestException("Некорректный числовой идентификатор: " + value);
        }
    }
}