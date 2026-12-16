package hr.backend.it;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Базовый класс для интеграционных тестов.
 * Требует: docker compose up -d + запущенное приложение на localhost:8080.
 */
abstract class BaseIT {

    protected static final String BASE_URL = "http://localhost:8080";
    protected static final HttpClient CLIENT = HttpClient.newHttpClient();

    protected static HttpResponse<String> get(String path, String role, String companyId) throws Exception {
        var builder = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .GET();
        if (role != null) builder.header("X-Role", role);
        if (companyId != null) builder.header("X-Company-Id", companyId);
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected static HttpResponse<String> post(String path, String role, String companyId, String body) throws Exception {
        var builder = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (role != null) builder.header("X-Role", role);
        if (companyId != null) builder.header("X-Company-Id", companyId);
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}