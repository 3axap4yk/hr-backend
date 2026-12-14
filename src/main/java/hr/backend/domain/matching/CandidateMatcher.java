package hr.backend.domain.matching;

import hr.backend.domain.Candidate;
import hr.backend.domain.Vacancy;
import hr.backend.domain.VacancyStatus;
import hr.backend.domain.exception.BadRequestException;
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
        if (vacancy == null || candidates == null) {
            throw new BadRequestException("Вакансия и список кандидатов обязательны");
        }
        if (!VacancyStatus.open.name().equals(vacancy.status)) {
            throw new ConflictException("Подбор доступен только для открытой вакансии");
        }
        List<MatchResult> results = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (candidate == null || candidate.candidateId == null) {
                throw new BadRequestException("Кандидат и его идентификатор обязательны");
            }
            boolean specialization = candidate.specialization.strip()
                    .equalsIgnoreCase(vacancy.specialization.strip());
            boolean experience = candidate.experienceYears >= vacancy.minExperienceYears;
            boolean salary = candidate.salaryExpectation.compareTo(vacancy.salaryBudgetMax) <= 0;
            Criteria criteria = new Criteria(
                    new Criterion(specialization ? 1 : 0, specialization
                            ? "Специализация совпадает" : "Специализация отличается"),
                    new Criterion(experience ? 1 : 0, experience
                            ? "Опыт не меньше требуемого" : "Опыта недостаточно"),
                    new Criterion(salary ? 1 : 0, salary
                            ? "Зарплатные ожидания в пределах бюджета" : "Зарплатные ожидания превышают бюджет"));
            int score = criteria.specialization().score() + criteria.experience().score() + criteria.salary().score();
            results.add(new MatchResult(candidate.candidateId, candidate.name, score, criteria));
        }
        // При равном балле порядок определяется ID, независимо от порядка входного списка.
        results.sort(Comparator.comparingInt(MatchResult::totalScore).reversed()
                .thenComparing(MatchResult::candidateId));
        return List.copyOf(results);
    }
}
