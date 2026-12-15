package hr.backend.api.matching;

import com.sun.net.httpserver.HttpExchange;
import hr.backend.api.common.JsonIO;
import hr.backend.api.common.Router;
import hr.backend.domain.Actor;
import hr.backend.service.matching.MatchingService;

import java.io.IOException;
import java.util.Map;

public class MatchingController {

    private final MatchingService service = new MatchingService();

    public void register(Router router) {
        router.add("GET", "/api/vacancies/{id}/matches", this::matches);
    }

    private void matches(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long id = Router.idParam(params, "id");
        JsonIO.send(exchange, 200, service.match(actor, id));
    }
}
