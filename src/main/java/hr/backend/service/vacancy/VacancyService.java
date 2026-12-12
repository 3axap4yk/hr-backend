package hr.backend.service.vacancy;

import hr.backend.domain.Vacancy;
import hr.backend.repository.vacancy.VacancyRepository;

import java.util.List;

public class VacancyService {
    private final VacancyRepository repository = new VacancyRepository();

    public List<Vacancy> getAllVacancies() {
        // TODO (B): Добавить проверки прав (role = recruiter or company)
        return repository.findAll();
    }

    public void createVacancy(Vacancy vacancy) {
        // TODO (B): Валидация полей, проверка прав, установка статуса "open"
        // repository.save(vacancy);
        throw new UnsupportedOperationException("Бизнес-логика создания еще не реализована");
    }
}