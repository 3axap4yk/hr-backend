package hr.backend.service.vacancy;

import hr.backend.domain.Vacancy;
import hr.backend.repository.vacancy.VacancyRepository;

import java.util.List;

public class VacancyService {
    private final VacancyRepository repository = new VacancyRepository();

    public List<Vacancy> getAllVacancies() {
        // TODO (B): Проверка ролей (company видит только свои)
        return repository.findAll();
    }

    public void createVacancy(Vacancy vacancy) {
        // TODO (B): Валидация, проверка что role=company
        repository.save(vacancy);
    }

    public void closeVacancy(Long vacancyId) {
        // TODO (B): Проверить, что есть started-кандидатура (repository.hasStartedApplication), иначе 409
        repository.updateStatus(vacancyId, "closed");
    }
}