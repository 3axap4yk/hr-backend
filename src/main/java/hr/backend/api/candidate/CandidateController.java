package hr.backend.api.candidate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import hr.backend.service.candidate.CandidateService;

import java.io.IOException;
import java.io.OutputStream;

public class CandidateController implements HttpHandler {
    private final CandidateService service = new CandidateService();
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if (path.equals("/api/candidates") && method.equals("GET")) {
            getAllCandidates(exchange);
        } else if (path.equals("/api/candidates") && method.equals("POST")) {
            createCandidate(exchange);
        } else {
            sendResponse(exchange, 404, "{\"error\": \"Not found\"}");
        }
    }

    private void getAllCandidates(HttpExchange exchange) throws IOException {
        String response = mapper.writeValueAsString(service.getAllCandidates());
        sendResponse(exchange, 200, response);
    }

    private void createCandidate(HttpExchange exchange) throws IOException {
        try {
            service.createCandidate(null);
            sendResponse(exchange, 201, "{}");
        } catch (UnsupportedOperationException e) {
            sendResponse(exchange, 501, "{\"error\": \"Not Implemented\"}");
        }
    }

    private void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, response.getBytes().length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response.getBytes());
        }
    }
}