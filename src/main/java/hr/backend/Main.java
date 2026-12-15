package hr.backend;

import com.sun.net.httpserver.HttpServer;
import hr.backend.api.common.ActorResolver;
import hr.backend.api.common.ErrorHandler;
import hr.backend.api.common.JsonIO;
import hr.backend.api.common.Router;
import hr.backend.domain.Candidate;
import hr.backend.domain.Role;
import hr.backend.domain.Vacancy;
import hr.backend.domain.exception.NotFoundException;
import hr.backend.domain.matching.CandidateMatcher;
import hr.backend.domain.matching.MatchResult;
import hr.backend.repository.candidate.CandidateRepository;
import hr.backend.repository.vacancy.VacancyRepository;
import hr.backend.service.candidate.CandidateService;
import hr.backend.service.company.CompanyService;
import hr.backend.service.vacancy.VacancyService;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        Router router = new Router(new ActorResolver(new CompanyService()));

        router.addPublic("GET", "/health", (exchange, actor, params) ->
                JsonIO.send(exchange, 200, Map.of("status", "ok")));

        // GET /api/vacancies — recruiter видит все, company только свои
        router.add("GET", "/api/vacancies", (exchange, actor, params) -> {
            var vacancies = new VacancyService().getAllVacancies(actor);
            JsonIO.send(exchange, 200, vacancies);
        });

        // POST /api/vacancies — только company
        router.add("POST", "/api/vacancies", (exchange, actor, params) -> {
            var body = JsonIO.readBody(exchange, Vacancy.class);
            var created = new VacancyService().createVacancy(body, actor);
            JsonIO.send(exchange, 201, created);
        });

        // POST /api/vacancies/{id}/close — только recruiter
        router.add("POST", "/api/vacancies/{id}/close", (exchange, actor, params) -> {
            long id = Router.idParam(params, "id");
            new VacancyService().closeVacancy(id, actor);
            JsonIO.send(exchange, 200, java.util.Map.of("vacancyId", id, "status", "closed"));
        });

        // GET /api/candidates — только recruiter
        router.add("GET", "/api/candidates", (exchange, actor, params) -> {
            var candidates = new CandidateService().getAllCandidates(actor);
            JsonIO.send(exchange, 200, candidates);
        });

        // POST /api/candidates — только recruiter
        router.add("POST", "/api/candidates", (exchange, actor, params) -> {
            var body = JsonIO.readBody(exchange, Candidate.class);
            var created = new CandidateService().createCandidate(body, actor);
            JsonIO.send(exchange, 201, created);
        });

        // GET /api/vacancies/{id}/matches — подбор кандидатов (только recruiter)
        router.add("GET", "/api/vacancies/{id}/matches", (exchange, actor, params) -> {
            actor.requireRole(Role.RECRUITER);                          // 1. только рекрутер
            long vacancyId = Router.idParam(params, "id");        // 2. достать id из пути

            Vacancy vacancy = new VacancyRepository().findById(vacancyId);
            if (vacancy == null) {                                      // 3. вакансия существует?
                throw new NotFoundException("Вакансия не найдена: " + vacancyId);
            }

            List<Candidate> candidates = new CandidateRepository().findAll();  // 4. все кандидаты
            List<MatchResult> matches = CandidateMatcher.match(vacancy, candidates); // 5. скоринг

            JsonIO.send(exchange, 200, Map.of(                         // 6. ответ
                    "vacancyId", vacancyId,
                    "matches", matches));
        });

        server.createContext("/", new ErrorHandler(router));

        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Server started on port 8080");
        System.out.println("Try: http://localhost:8080/health");
    }
}