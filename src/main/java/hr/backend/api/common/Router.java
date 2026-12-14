package hr.backend.api.common;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import hr.backend.domain.Actor;
import hr.backend.domain.exception.BadRequestException;
import hr.backend.domain.exception.NotFoundException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Router implements HttpHandler {

    /** Обработчик одного маршрута. actor == null у публичных маршрутов. */
    @FunctionalInterface
    public interface Route {
        void handle(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException;
    }

    private final List<RouteEntry> routes = new ArrayList<>();
    private final ActorResolver actorResolver;

    public Router(ActorResolver actorResolver) {
        this.actorResolver = actorResolver;
    }

    /** Маршрут с проверкой заголовков X-Role / X-Company-Id. */
    public void add(String method, String pattern, Route route) {
        routes.add(new RouteEntry(method, split(pattern), route, false));
    }

    /** Маршрут без заголовков (например, /health). */
    public void addPublic(String method, String pattern, Route route) {
        routes.add(new RouteEntry(method, split(pattern), route, true));
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String rawPath = exchange.getRequestURI().getPath();
        String[] path = split(rawPath);

        for (RouteEntry entry : routes) {
            Map<String, String> params = entry.match(method, path);
            if (params == null) {
                continue;
            }
            Actor actor = entry.isPublic ? null : actorResolver.resolve(exchange);
            entry.route.handle(exchange, actor, params);
            return;
        }
        throw new NotFoundException("Маршрут не найден: " + method + " " + rawPath);
    }

    /** Достаёт числовой параметр пути, при ошибке 400. */
    public static long idParam(Map<String, String> params, String name) {
        String value = params.get(name);
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new BadRequestException("Некорректный идентификатор: " + value);
        }
    }

    private static String[] split(String path) {
        String trimmed = path.replaceAll("^/+|/+$", "");
        return trimmed.isEmpty() ? new String[0] : trimmed.split("/");
    }

    private static final class RouteEntry {
        private final String method;
        private final String[] segments;
        private final Route route;
        private final boolean isPublic;

        private RouteEntry(String method, String[] segments, Route route, boolean isPublic) {
            this.method = method;
            this.segments = segments;
            this.route = route;
            this.isPublic = isPublic;
        }

        /** Возвращает параметры пути, если маршрут подходит, иначе null. */
        private Map<String, String> match(String requestMethod, String[] path) {
            if (!method.equals(requestMethod) || segments.length != path.length) {
                return null;
            }
            Map<String, String> params = new HashMap<>();
            for (int i = 0; i < segments.length; i++) {
                String s = segments[i];
                if (s.startsWith("{") && s.endsWith("}")) {
                    params.put(s.substring(1, s.length() - 1), path[i]);
                } else if (!s.equals(path[i])) {
                    return null;
                }
            }
            return params;
        }
    }
}