package hr.backend.api.candidate;

import com.sun.net.httpserver.HttpExchange;
import hr.backend.api.common.JsonIO;
import hr.backend.api.common.Router;
import hr.backend.domain.Actor;
import hr.backend.domain.Candidate;
import hr.backend.service.candidate.CandidateService;

import java.io.IOException;
import java.util.Map;

public class CandidateController {
    private final CandidateService service = new CandidateService();

    public void register(Router router) {
        router.add("GET", "/api/candidates", this::list);
        router.add("POST", "/api/candidates", this::create);
        router.add("GET", "/api/candidates/{id}", this::get);
    }

    private void list(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        JsonIO.send(exchange, 200, service.getAllCandidates(actor));
    }

    private void get(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long candidateId = Router.idParam(params, "id");
        JsonIO.send(exchange, 200, service.getCandidate(actor, candidateId));
    }

    private void create(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        Candidate input = JsonIO.readBody(exchange, Candidate.class);
        JsonIO.send(exchange, 201, service.createCandidate(actor, input));
    }
}