package hr.backend.service.vacancy;

import hr.backend.config.Transaction;
import hr.backend.domain.Actor;
import hr.backend.domain.Role;
import hr.backend.domain.Vacancy;
import hr.backend.domain.exception.BadRequestException;
import hr.backend.domain.exception.ConflictException;
import hr.backend.domain.exception.ForbiddenException;
import hr.backend.domain.exception.NotFoundException;
import hr.backend.domain.transition.TransitionRules;
import hr.backend.repository.application.ApplicationRepository;
import hr.backend.repository.vacancy.VacancyRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class VacancyService {

    private final VacancyRepository vacancyRepository;
    private final ApplicationRepository applicationRepository;
    private final Function<Transaction.Work<Map<String, Object>>, Map<String, Object>> runTransaction;

    public VacancyService() {
        this(new VacancyRepository(), new ApplicationRepository(), Transaction::run);
    }

    VacancyService(VacancyRepository vacancyRepository, ApplicationRepository applicationRepository) {
        this(vacancyRepository, applicationRepository, Transaction::run);
    }

    VacancyService(VacancyRepository vacancyRepository,
                   ApplicationRepository applicationRepository,
                   Function<Transaction.Work<Map<String, Object>>, Map<String, Object>> runTransaction) {
        this.vacancyRepository = vacancyRepository;
        this.applicationRepository = applicationRepository;
        this.runTransaction = runTransaction;
    }

    /** Создаёт вакансию от имени компании. Статус open и companyId ставит сервис, не клиент. */
    public Vacancy createVacancy(Actor actor, Vacancy input) {
        actor.requireRole(Role.COMPANY);
        validate(input);

        Vacancy vacancy = new Vacancy();
        vacancy.companyId = actor.companyId();
        vacancy.title = input.title.trim();
        vacancy.specialization = input.specialization.trim();
        vacancy.minExperienceYears = input.minExperienceYears;
        vacancy.salaryBudgetMax = input.salaryBudgetMax;
        vacancy.status = "open";

        vacancyRepository.save(vacancy);
        return vacancy;
    }

    /** Рекрутер видит все вакансии, компания только свои. */
    public List<Vacancy> getVacancies(Actor actor) {
        List<Vacancy> all = vacancyRepository.findAll();
        if (actor.isRecruiter()) {
            return all;
        }
        return all.stream()
                .filter(v -> v.companyId.equals(actor.companyId()))
                .collect(Collectors.toList());
    }

    /** Карточка вакансии со списком предложенных кандидатур. */
    public Map<String, Object> getVacancyCard(Actor actor, long vacancyId) {
        Vacancy v = vacancyRepository.findById(vacancyId);
        if (v == null) {
            throw new NotFoundException("Вакансия не найдена: " + vacancyId);
        }
        if (actor.isCompany() && !v.companyId.equals(actor.companyId())) {
            throw new ForbiddenException("Вакансия принадлежит другой компании");
        }

        Map<String, Object> card = new LinkedHashMap<>();
        card.put("vacancyId", v.vacancyId);
        card.put("companyId", v.companyId);
        card.put("title", v.title);
        card.put("specialization", v.specialization);
        card.put("minExperienceYears", v.minExperienceYears);
        card.put("salaryBudgetMax", v.salaryBudgetMax);
        card.put("status", v.status);

        List<Map<String, Object>> applications = new ArrayList<>();
        for (Map<String, Object> row : applicationRepository.findDetailedByVacancyId(vacancyId)) {
            Map<String, Object> candidate = new LinkedHashMap<>();
            candidate.put("candidateId", row.get("candidateId"));
            candidate.put("name", row.get("candidateName"));
            candidate.put("specialization", row.get("candidateSpecialization"));
            candidate.put("experienceYears", row.get("candidateExperience"));
            candidate.put("salaryExpectation", row.get("candidateSalary"));

            Map<String, Object> application = new LinkedHashMap<>();
            application.put("applicationId", row.get("applicationId"));
            application.put("status", row.get("status"));
            application.put("candidate", candidate);
            applications.add(application);
        }
        card.put("applications", applications);
        return card;
    }

    /**
     * Закрывает вакансию: только рекрутер, нужна хотя бы одна кандидатура started.
     * Вакансия читается под блокировкой (FOR UPDATE), чтобы параллельное предложение
     * кандидата не создало запись на уже закрывающейся вакансии.
     */
    public Map<String, Object> closeVacancy(Actor actor, long vacancyId) {
        return runTransaction.apply(conn -> {
            Vacancy vacancy = vacancyRepository.findByIdForUpdate(conn, vacancyId);
            if (vacancy == null) {
                throw new NotFoundException("Вакансия не найдена: " + vacancyId);
            }
            boolean hasStarted = vacancyRepository.hasStartedApplication(vacancyId);
            TransitionRules.close(vacancy, actor, hasStarted);

            int updated = vacancyRepository.updateStatusIfCurrent(conn, vacancyId, "open", "closed");
            if (updated == 0) {
                throw new ConflictException("Вакансия уже закрыта");
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("vacancyId", vacancyId);
            result.put("status", "closed");
            return result;
        });
    }

    private void validate(Vacancy input) {
        if (input == null) {
            throw new BadRequestException("Пустое тело запроса");
        }
        // Проверяем только поля, которые приходят от клиента.
        // companyId и status выставляет сервис, поэтому DomainValidator.vacancy
        // (который требует companyId) здесь не подходит целиком.
        if (input.title == null || input.title.isBlank()) {
            throw new BadRequestException("Поле title не должно быть пустым");
        }
        if (input.specialization == null || input.specialization.isBlank()) {
            throw new BadRequestException("Поле specialization не должно быть пустым");
        }
        if (input.minExperienceYears == null || input.minExperienceYears < 0) {
            throw new BadRequestException("Поле minExperienceYears должно быть целым числом не меньше 0");
        }
        if (input.salaryBudgetMax == null || input.salaryBudgetMax.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Поле salaryBudgetMax должно быть положительным числом");
        }
    }
}