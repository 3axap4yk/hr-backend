package hr.backend.api.analytics;

import com.sun.net.httpserver.HttpExchange;
import hr.backend.api.common.JsonIO;
import hr.backend.api.common.Router;
import hr.backend.domain.Actor;
import hr.backend.service.analytics.AnalyticsService;

import java.io.IOException;
import java.util.Map;

public class AnalyticsController {

    private final AnalyticsService service = new AnalyticsService();

    public void register(Router router) {
        router.add("GET", "/api/analytics/summary", this::summary);
        router.add("GET", "/api/analytics/proposals-by-vacancy", this::proposalsByVacancy);
    }

    private void summary(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        JsonIO.send(exchange, 200, service.summary(actor));
    }

    private void proposalsByVacancy(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        JsonIO.send(exchange, 200, service.proposalsByVacancy(actor));
    }
}