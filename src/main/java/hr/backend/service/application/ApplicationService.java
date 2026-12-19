package hr.backend.service.application;

import hr.backend.config.Transaction;
import hr.backend.domain.*;
import hr.backend.domain.exception.BadRequestException;
import hr.backend.domain.exception.ConflictException;
import hr.backend.domain.exception.ForbiddenException;
import hr.backend.domain.exception.NotFoundException;
import hr.backend.domain.transition.TransitionRules;
import hr.backend.domain.validation.DomainValidator;
import hr.backend.repository.application.ApplicationHistoryRepository;
import hr.backend.repository.application.ApplicationRepository;
import hr.backend.repository.candidate.CandidateRepository;
import hr.backend.repository.relocation.RelocationChecklistRepository;
import hr.backend.repository.vacancy.VacancyRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationHistoryRepository historyRepository;
    private final RelocationChecklistRepository checklistRepository;
    private final VacancyRepository vacancyRepository;
    private final CandidateRepository candidateRepository;
    private final Consumer<Transaction.Work<Void>> runTransaction;

    public ApplicationService() {
        this(new ApplicationRepository(), new ApplicationHistoryRepository(),
                new RelocationChecklistRepository(), new VacancyRepository(), new CandidateRepository());
    }

    ApplicationService(ApplicationRepository applicationRepository,
                       ApplicationHistoryRepository historyRepository,
                       RelocationChecklistRepository checklistRepository,
                       VacancyRepository vacancyRepository,
                       CandidateRepository candidateRepository) {
        this(applicationRepository, historyRepository, checklistRepository, vacancyRepository,
                candidateRepository, Transaction::run);
    }

    ApplicationService(ApplicationRepository applicationRepository,
                       ApplicationHistoryRepository historyRepository,
                       RelocationChecklistRepository checklistRepository,
                       VacancyRepository vacancyRepository,
                       CandidateRepository candidateRepository,
                       Consumer<Transaction.Work<Void>> runTransaction) {
        this.runTransaction = runTransaction;
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.checklistRepository = checklistRepository;
        this.vacancyRepository = vacancyRepository;
        this.candidateRepository = candidateRepository;
    }

    /** Предложить кандидата на вакансию (рекрутер). */
    public Map<String, Object> propose(Actor actor, long vacancyId, Long candidateId) {
        if (candidateId == null) {
            throw new BadRequestException("Не указан candidateId");
        }
        // Быстрая проверка до транзакции (для 400/403/404 без открытия транзакции).
        Vacancy vacancyPre = requireVacancy(vacancyId);
        Candidate candidate = candidateRepository.findById(candidateId);
        if (candidate == null) {
            throw new NotFoundException("Кандидат не найден: " + candidateId);
        }
        boolean pairExistsPre = applicationRepository.existsByVacancyAndCandidate(vacancyId, candidateId);
        TransitionRules.propose(vacancyPre, actor, pairExistsPre);

        Application app = new Application();
        app.vacancyId = vacancyId;
        app.candidateId = candidateId;
        app.status = ApplicationStatus.proposed.name();

        // Внутри транзакции — повторная проверка под локом вакансии (защита от гонки с close).
        runTransaction.accept(conn -> {
            Vacancy vacancy = vacancyRepository.findByIdForUpdate(conn, vacancyId);
            if (vacancy == null) {
                throw new NotFoundException("Вакансия не найдена: " + vacancyId);
            }
            boolean pairExists = applicationRepository.existsByVacancyAndCandidate(vacancyId, candidateId);
            TransitionRules.propose(vacancy, actor, pairExists);

            applicationRepository.save(conn, app);
            historyRepository.save(conn, app.applicationId, null, "proposed", "recruiter", null);
            return null;
        });

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("applicationId", app.applicationId);
        result.put("vacancyId", vacancyId);
        result.put("candidateId", candidateId);
        result.put("status", "proposed");
        return result;
    }

    /** Принять предложение (company-владелец). */
    public Map<String, Object> accept(Actor actor, long applicationId) {
        return transition(actor, applicationId, ApplicationStatus.accepted, null);
    }

    /** Отклонить предложение (company-владелец), причина обязательна. */
    public Map<String, Object> reject(Actor actor, long applicationId, String reason) {
        return transition(actor, applicationId, ApplicationStatus.rejected, reason);
    }

    /** Подтвердить офер (company-владелец): статус + чек-лист + история одной транзакцией. */
    public Map<String, Object> confirmOffer(Actor actor, long applicationId) {
        return transition(actor, applicationId, ApplicationStatus.offer_confirmed, null);
    }

    /** Выход на работу (рекрутер). */
    public Map<String, Object> start(Actor actor, long applicationId) {
        return transition(actor, applicationId, ApplicationStatus.started, null);
    }

    private Map<String, Object> transition(Actor actor, long applicationId,
                                           ApplicationStatus to, String rejectionReason) {
        // 1. Быстрая проверка до транзакции: NotFound/Forbidden/Conflict по ролям и статусам.
        Application app = applicationRepository.findById(applicationId);
        if (app == null) {
            throw new NotFoundException("Кандидатура не найдена: " + applicationId);
        }
        Vacancy vacancyPre = requireVacancy(app.vacancyId);
        ApplicationStatus fromPre = DomainValidator.applicationStatus(app.status);
        TransitionRules.transition(vacancyPre, fromPre, to, actor, rejectionReason);

        String roleValue = actor.role().value();
        String reason = to == ApplicationStatus.rejected ? rejectionReason : null;

        // 2. Транзакция: блокируем вакансию (FOR UPDATE), перечитываем кандидатуру,
        //    повторно проверяем переход и атомарно меняем статус условным UPDATE.
        runTransaction.accept(conn -> {
            Vacancy vacancy = vacancyRepository.findByIdForUpdate(conn, app.vacancyId);
            if (vacancy == null) {
                throw new NotFoundException("Вакансия не найдена: " + app.vacancyId);
            }
            Application fresh = applicationRepository.findByIdForUpdate(conn, applicationId);
            if (fresh == null) {
                throw new NotFoundException("Кандидатура не найдена: " + applicationId);
            }
            ApplicationStatus from = DomainValidator.applicationStatus(fresh.status);
            TransitionRules.transition(vacancy, from, to, actor, rejectionReason);

            int updated = applicationRepository.updateStatusIfCurrent(
                    conn, applicationId, from.name(), to.name());
            if (updated == 0) {
                throw new ConflictException("Статус кандидатуры уже изменился");
            }
            if (to == ApplicationStatus.offer_confirmed) {
                checklistRepository.createDefaultItems(conn, applicationId);
            }
            historyRepository.save(conn, applicationId, from.name(), to.name(), roleValue, reason);
            return null;
        });

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("applicationId", applicationId);
        result.put("status", to.name());
        return result;
    }

    /** История кандидатуры: recruiter — любую, company — только по своим вакансиям. */
    public List<Map<String, Object>> history(Actor actor, long applicationId) {
        Application app = applicationRepository.findById(applicationId);
        if (app == null) {
            throw new NotFoundException("Кандидатура не найдена: " + applicationId);
        }
        if (actor.isCompany()) {
            Vacancy vacancy = vacancyRepository.findById(app.vacancyId);
            if (vacancy == null || !vacancy.companyId.equals(actor.companyId())) {
                throw new ForbiddenException("История доступна только по вакансиям вашей компании");
            }
        }
        return historyRepository.findByApplicationId(applicationId);
    }

    /** Чек-лист кандидатуры (рекрутер). Если чек-листа ещё нет — 409. */
    public List<ChecklistItem> checklist(Actor actor, long applicationId) {
        actor.requireRole(Role.RECRUITER);
        requireApplication(applicationId);
        List<ChecklistItem> items = checklistRepository.findByApplicationId(applicationId);
        if (items.isEmpty()) {
            throw new ConflictException("Чек-лист ещё не создан (нужен подтверждённый офер)");
        }
        return items;
    }

    /** Отметить пункт чек-листа (рекрутер). Пункт обязан принадлежать кандидатуре, иначе 404. */
    public ChecklistItem completeChecklistItem(Actor actor, long applicationId, long itemId) {
        actor.requireRole(Role.RECRUITER);
        requireApplication(applicationId);
        if (checklistRepository.findByApplicationId(applicationId).isEmpty()) {
            throw new ConflictException("Чек-лист ещё не создан (нужен подтверждённый офер)");
        }
        ChecklistItem item = checklistRepository.findByApplicationAndItem(applicationId, itemId);
        if (item == null) {
            throw new NotFoundException("Пункт чек-листа не найден у этой кандидатуры: " + itemId);
        }
        ChecklistItem updated = checklistRepository.markCompleted(applicationId, itemId);
        if (updated == null) {
            throw new NotFoundException("Пункт чек-листа не найден у этой кандидатуры: " + itemId);
        }
        return updated;
    }

    /**
     * CSV-выгрузка кандидатур по вакансии.
     * recruiter — любую вакансию, company — только свою (иначе 403).
     */
    public String vacancyApplicationsCsv(Actor actor, long vacancyId) {
        Vacancy vacancy = requireVacancy(vacancyId);
        if (actor.isCompany() && !vacancy.companyId.equals(actor.companyId())) {
            throw new ForbiddenException("Вакансия принадлежит другой компании");
        }
        List<Map<String, Object>> rows = applicationRepository.findForCsvByVacancyId(vacancyId);

        StringBuilder csv = new StringBuilder();
        csv.append("applicationId,candidateId,candidateName,specialization,experienceYears,salaryExpectation,status\n");
        for (Map<String, Object> row : rows) {
            csv.append(csvField(row.get("applicationId"))).append(',')
                    .append(csvField(row.get("candidateId"))).append(',')
                    .append(csvField(row.get("candidateName"))).append(',')
                    .append(csvField(row.get("candidateSpecialization"))).append(',')
                    .append(csvField(row.get("candidateExperience"))).append(',')
                    .append(csvField(row.get("candidateSalary"))).append(',')
                    .append(csvField(row.get("status"))).append('\n');
        }
        return csv.toString();
    }

    private static String csvField(Object value) {
        if (value == null) {
            return "";
        }
        String s = String.valueOf(value);
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private Vacancy requireVacancy(long vacancyId) {
        Vacancy v = vacancyRepository.findById(vacancyId);
        if (v == null) {
            throw new NotFoundException("Вакансия не найдена: " + vacancyId);
        }
        return v;
    }

    private void requireApplication(long applicationId) {
        if (applicationRepository.findById(applicationId) == null) {
            throw new NotFoundException("Кандидатура не найдена: " + applicationId);
        }
    }
}