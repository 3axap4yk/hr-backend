package hr.backend.domain.matching;

import hr.backend.domain.Candidate;
import hr.backend.domain.Vacancy;
import hr.backend.domain.VacancyStatus;
import hr.backend.domain.validation.DomainValidator;
import hr.backend.domain.exception.ConflictException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static hr.backend.domain.matching.MatchResult.Criteria;
import static hr.backend.domain.matching.MatchResult.Criterion;

/** Чистый расчёт подбора: входные объекты и коллекция кандидатов не изменяются. */
public final class CandidateMatcher {
    private CandidateMatcher() {}

    public static List<MatchResult> match(Vacancy vacancy, List<Candidate> candidates) {
        DomainValidator.vacancy(vacancy);
        DomainValidator.required(candidates, "Список кандидатов");
        if (DomainValidator.vacancyStatus(vacancy.status) != VacancyStatus.open) {
            throw new ConflictException("Подбор доступен только для открытой вакансии");
        }
        List<MatchResult> results = new ArrayList<>();
        for (Candidate candidate : candidates) {
            DomainValidator.candidate(candidate);
            DomainValidator.required(candidate.candidateId, "Идентификатор кандидата");
            boolean specialization = candidate.specialization.strip()
                    .equalsIgnoreCase(vacancy.specialization.strip());
            boolean experience = candidate.experienceYears >= vacancy.minExperienceYears;
            boolean salary = candidate.salaryExpectation.compareTo(vacancy.salaryBudgetMax) <= 0;
            Criteria criteria = new Criteria(
                    new Criterion(specialization ? 1 : 0, specialization
                            ? "Специализация совпадает: " + candidate.specialization.strip() + " и " + vacancy.specialization.strip()
                            : "Специализации различаются: " + candidate.specialization.strip() + " и " + vacancy.specialization.strip()),
                    new Criterion(experience ? 1 : 0, "Опыт " + years(candidate.experienceYears)
                            + ", требуется " + years(vacancy.minExperienceYears)),
                    new Criterion(salary ? 1 : 0, salary
                            ? "Ожидания " + candidate.salaryExpectation.toPlainString() + " не превышают бюджет " + vacancy.salaryBudgetMax.toPlainString()
                            : "Ожидания " + candidate.salaryExpectation.toPlainString() + " превышают бюджет " + vacancy.salaryBudgetMax.toPlainString()));
            int score = criteria.specialization().score() + criteria.experience().score() + criteria.salary().score();
            results.add(new MatchResult(candidate.candidateId, candidate.name, score, criteria));
        }
        // При равном балле порядок определяется ID, независимо от порядка входного списка.
        results.sort(Comparator.comparingInt(MatchResult::totalScore).reversed()
                .thenComparing(MatchResult::candidateId));
        return List.copyOf(results);
    }
    private static String years(int value) {
        int lastTwo = value % 100;
        String unit = lastTwo >= 11 && lastTwo <= 14 ? "лет"
                : switch (value % 10) {
                    case 1 -> "год";
                    case 2, 3, 4 -> "года";
                    default -> "лет";
                };
        return value + " " + unit;
    }
}
