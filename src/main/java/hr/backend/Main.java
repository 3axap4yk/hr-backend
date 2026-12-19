package hr.backend;

import com.sun.net.httpserver.HttpServer;
import hr.backend.api.analytics.AnalyticsController;
import hr.backend.api.application.ApplicationController;
import hr.backend.api.candidate.CandidateController;
import hr.backend.api.common.ActorResolver;
import hr.backend.api.common.ErrorHandler;
import hr.backend.api.common.JsonIO;
import hr.backend.api.common.Router;
import hr.backend.api.matching.MatchingController;
import hr.backend.api.vacancy.VacancyController;
import hr.backend.service.company.CompanyService;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) throws Exception {
        int port = resolvePort();
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        Router router = new Router(new ActorResolver(new CompanyService()));

        router.addPublic("GET", "/health", (exchange, actor, params) ->
                JsonIO.send(exchange, 200, Map.of("status", "ok")));

        new VacancyController().register(router);
        new CandidateController().register(router);
        new MatchingController().register(router);
        new ApplicationController().register(router);
        new AnalyticsController().register(router);

        server.createContext("/", new ErrorHandler(router));

        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Server started on port " + port);
        System.out.println("Try: http://localhost:" + port + "/health");
    }

    private static int resolvePort() {
        String env = System.getenv("SERVER_PORT");
        if (env != null && !env.isBlank()) {
            return Integer.parseInt(env.trim());
        }
        Properties props = new Properties();
        try (InputStream in = Main.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // fallback
        }
        String port = props.getProperty("server.port", "8080");
        return Integer.parseInt(port.trim());
    }
}