package hr.backend.domain.transition;

import hr.backend.domain.Actor;
import hr.backend.domain.ApplicationStatus;
import hr.backend.domain.Role;
import hr.backend.domain.Vacancy;
import hr.backend.domain.VacancyStatus;
import hr.backend.domain.exception.ConflictException;
import hr.backend.domain.exception.ForbiddenException;
import hr.backend.domain.validation.DomainValidator;

/**
 * Правила переходов без изменения входных объектов и обращения к БД.
 * Вызывающий код проверяет существование объектов и компании, передаёт актуальные факты
 * о дубле пары и наличии started-кандидатуры и атомарно сохраняет статус с историей.
 */
public final class TransitionRules {
    private TransitionRules() {}

    public record Decision(ApplicationStatus status) {}

    public static Decision propose(Vacancy vacancy, Actor actor, boolean pairExists) {
        requireRole(actor, Role.RECRUITER);
        requireOpen(vacancy);
        if (pairExists) {
            throw new ConflictException("Кандидат уже предложен на эту вакансию");
        }
        return new Decision(ApplicationStatus.proposed);
    }

    public static Decision transition(Vacancy vacancy, ApplicationStatus from, ApplicationStatus to,
            Actor actor, String rejectionReason) {
        DomainValidator.required(from, "Текущий статус кандидатуры");
        DomainValidator.required(to, "Новый статус кандидатуры");
        if (to == ApplicationStatus.accepted || to == ApplicationStatus.rejected
                || to == ApplicationStatus.offer_confirmed) {
            requireRole(actor, Role.COMPANY);
            DomainValidator.required(vacancy, "Вакансия");
            String companyId = actor.companyId();
            if (companyId == null || companyId.isBlank() || !companyId.equals(vacancy.companyId)) {
                throw new ForbiddenException("Действие доступно только компании-владельцу вакансии");
            }
        } else {
            requireRole(actor, Role.RECRUITER);
        }
        requireOpen(vacancy);
        // Повторный офер — конфликт по контракту API. История и чек-лист не создаются повторно.
        boolean allowed = from == ApplicationStatus.proposed
                && (to == ApplicationStatus.accepted || to == ApplicationStatus.rejected)
                || from == ApplicationStatus.accepted && to == ApplicationStatus.offer_confirmed
                || from == ApplicationStatus.offer_confirmed && to == ApplicationStatus.started;
        if (!allowed) {
            throw new ConflictException("Недопустимый переход кандидатуры: " + from + " -> " + to);
        }
        if (to == ApplicationStatus.rejected) {
            DomainValidator.text(rejectionReason, "Причина отказа");
        }
        return new Decision(to);
    }

    public static VacancyStatus close(Vacancy vacancy, Actor actor, boolean hasStartedApplication) {
        requireRole(actor, Role.RECRUITER);
        requireOpen(vacancy);
        if (!hasStartedApplication) {
            throw new ConflictException("Закрытие требует хотя бы одной кандидатуры со статусом started");
        }
        return VacancyStatus.closed;
    }

    private static void requireOpen(Vacancy vacancy) {
        DomainValidator.required(vacancy, "Вакансия");
        if (DomainValidator.vacancyStatus(vacancy.status) != VacancyStatus.open) {
            throw new ConflictException("Вакансия закрыта");
        }
    }

    private static void requireRole(Actor actor, Role role) {
        if (actor == null) {
            throw new ForbiddenException("Не указан участник действия");
        }
        actor.requireRole(role);
    }
}
