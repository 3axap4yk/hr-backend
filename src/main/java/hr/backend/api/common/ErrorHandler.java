package hr.backend.api.common;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import hr.backend.domain.exception.ApiException;

import java.io.IOException;

public class ErrorHandler implements HttpHandler {

    private final HttpHandler delegate;

    public ErrorHandler(HttpHandler delegate) {
        this.delegate = delegate;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            delegate.handle(exchange);
        } catch (ApiException e) {
            JsonIO.sendError(exchange, e.getStatus(), e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            JsonIO.sendError(exchange, 500, "Внутренняя ошибка сервера");
        } finally {
            exchange.close();
        }
    }
}