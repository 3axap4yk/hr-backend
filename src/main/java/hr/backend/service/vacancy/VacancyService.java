package hr.backend.service.vacancy;

import hr.backend.domain.Actor;
import hr.backend.domain.Role;
import hr.backend.domain.Vacancy;
import hr.backend.domain.VacancyStatus;
import hr.backend.domain.exception.ConflictException;
import hr.backend.domain.exception.NotFoundException;
import hr.backend.domain.transition.TransitionRules;
import hr.backend.domain.validation.DomainValidator;
import hr.backend.repository.vacancy.VacancyRepository;

import java.util.List;

public class VacancyService {
    private final VacancyRepository repository = new VacancyRepository();

    /** Recruiter видит все вакансии, company — только свои. */
    public List<Vacancy> getAllVacancies(Actor actor) {
        DomainValidator.required(actor, "Участник действия");
        List<Vacancy> all = repository.findAll();
        if (actor.isRecruiter()) {
            return all;
        }
        return all.stream()
                .filter(v -> actor.companyId().equals(v.companyId))
                .toList();
    }

    /** Создать вакансию. Только company, поля валидируются. */
    public Vacancy createVacancy(Vacancy vacancy, Actor actor) {
        actor.requireRole(Role.COMPANY);
        vacancy.companyId = actor.companyId();
        vacancy.status = VacancyStatus.open.name();
        DomainValidator.vacancy(vacancy);
        repository.save(vacancy);
        return vacancy;
    }

    /** Закрыть вакансию. Только recruiter, нужна хотя бы одна started-кандидатура. */
    public void closeVacancy(Long vacancyId, Actor actor) {
        Vacancy vacancy = repository.findById(vacancyId);
        if (vacancy == null) {
            throw new NotFoundException("Вакансия не найдена: " + vacancyId);
        }
        boolean hasStarted = repository.hasStartedApplication(vacancyId);
        TransitionRules.close(vacancy, actor, hasStarted);
        repository.updateStatus(vacancyId, VacancyStatus.closed.name());
    }
}