package hr.backend.api.vacancy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import hr.backend.service.vacancy.VacancyService;

import java.io.IOException;
import java.io.OutputStream;

public class VacancyController implements HttpHandler {
    private final VacancyService service = new VacancyService();
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if (path.equals("/api/vacancies") && method.equals("GET")) {
            getAllVacancies(exchange);
        } else if (path.equals("/api/vacancies") && method.equals("POST")) {
            createVacancy(exchange);
        } else {
            sendResponse(exchange, 404, "{\"error\": \"Not found\"}");
        }
    }

    private void getAllVacancies(HttpExchange exchange) throws IOException {
        String response = mapper.writeValueAsString(service.getAllVacancies());
        sendResponse(exchange, 200, response);
    }

    private void createVacancy(HttpExchange exchange) throws IOException {
        try {
            // Пока заглушка, B перепишет это через сервис
            service.createVacancy(null);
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