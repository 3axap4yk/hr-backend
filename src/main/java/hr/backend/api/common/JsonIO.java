package hr.backend.api.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import hr.backend.domain.exception.BadRequestException;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

public final class JsonIO {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(DeserializationFeature.ACCEPT_FLOAT_AS_INT, false);

    private JsonIO() {
    }

    /** Читает тело запроса как JSON и превращает его в объект нужного типа. */
    public static <T> T readBody(HttpExchange exchange, Class<T> type) throws IOException {
        byte[] bytes = exchange.getRequestBody().readAllBytes();
        if (new String(bytes, StandardCharsets.UTF_8).isBlank()) {
            throw new BadRequestException("Тело запроса пустое");
        }
        try {
            return MAPPER.readValue(bytes, type);
        } catch (JsonProcessingException e) {
            throw new BadRequestException("Некорректный JSON в теле запроса: " + e.getOriginalMessage());
        }
    }

    /** Отправляет объект как JSON с указанным кодом ответа (UTF-8). */
    public static void send(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = MAPPER.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    /** Отправляет ошибку в едином формате {"error": "..."}. */
    public static void sendError(HttpExchange exchange, int status, String message) throws IOException {
        send(exchange, status, Collections.singletonMap("error", message));
    }
}