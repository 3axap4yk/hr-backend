package hr.backend;

import com.sun.net.httpserver.HttpServer;
import hr.backend.api.candidate.CandidateController;
import hr.backend.api.common.ActorResolver;
import hr.backend.api.common.ErrorHandler;
import hr.backend.api.common.JsonIO;
import hr.backend.api.common.Router;
import hr.backend.api.vacancy.VacancyController;
import hr.backend.service.company.CompanyService;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        Router router = new Router(new ActorResolver(new CompanyService()));

        router.addPublic("GET", "/health", (exchange, actor, params) ->
                JsonIO.send(exchange, 200, Map.of("status", "ok")));

        // Старые контроллеры: временно, пока срезы не перенесены на Router.
        // Каждую строку удаляем, когда соответствующие маршруты переехали в Router.
        server.createContext("/api/vacancies", new VacancyController());
        server.createContext("/api/candidates", new CandidateController());

        server.createContext("/", new ErrorHandler(router));

        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Server started on port 8080");
        System.out.println("Try: http://localhost:8080/health");
    }
}