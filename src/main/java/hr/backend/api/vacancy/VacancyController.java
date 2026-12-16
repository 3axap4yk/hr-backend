package hr.backend.api.vacancy;

import com.sun.net.httpserver.HttpExchange;
import hr.backend.api.common.JsonIO;
import hr.backend.api.common.Router;
import hr.backend.domain.Actor;
import hr.backend.domain.Vacancy;
import hr.backend.service.vacancy.VacancyService;

import java.io.IOException;
import java.util.Map;

public class VacancyController {

    private final VacancyService service = new VacancyService();

    /** Регистрирует маршруты вакансий в роутере. */
    public void register(Router router) {
        router.add("POST", "/api/vacancies", this::create);
        router.add("GET", "/api/vacancies", this::list);
        router.add("GET", "/api/vacancies/{id}", this::get);
        router.add("POST", "/api/vacancies/{id}/close", this::close);
    }

    private void create(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        Vacancy input = JsonIO.readBody(exchange, Vacancy.class);
        JsonIO.send(exchange, 201, service.createVacancy(actor, input));
    }

    private void list(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        JsonIO.send(exchange, 200, service.getVacancies(actor));
    }

    private void get(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long id = Router.idParam(params, "id");
        JsonIO.send(exchange, 200, service.getVacancyCard(actor, id));
    }

    private void close(HttpExchange exchange, Actor actor, Map<String, String> params) throws IOException {
        long id = Router.idParam(params, "id");
        JsonIO.send(exchange, 200, service.closeVacancy(actor, id));
    }
}
