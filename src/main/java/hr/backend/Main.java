package hr.backend;

import com.sun.net.httpserver.HttpServer;
import hr.backend.api.candidate.CandidateController;
import hr.backend.api.vacancy.VacancyController;
import hr.backend.api.common.HealthController;

import java.net.InetSocketAddress;

public class Main {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // Привязываем контроллеры к путям
        server.createContext("/health", new HealthController());
        server.createContext("/api/vacancies", new VacancyController());
        server.createContext("/api/candidates", new CandidateController());

        server.setExecutor(null);
        server.start();
        System.out.println("Server started on port 8080");
        System.out.println("Try: http://localhost:8080/health");
    }
}