package hr.backend.service.analytics;

import hr.backend.domain.Actor;
import hr.backend.repository.analytics.AnalyticsRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsService {

    private final AnalyticsRepository repository = new AnalyticsRepository();

    /** Сводка: recruiter — по всем данным, company — только по своим вакансиям и кандидатурам. */
    public Map<String, Object> summary(Actor actor) {
        Map<String, Integer> vacancies;
        Map<String, Integer> applications;

        if (actor.isRecruiter()) {
            vacancies = repository.countVacanciesByStatus();
            applications = repository.countApplicationsByStatus();
        } else {
            Map<String, Object> scoped = repository.analyticsForCompany(actor.companyId());
            vacancies = castIntMap(scoped.get("vacancies"));
            applications = castIntMap(scoped.get("applications"));
        }

        Map<String, Integer> vacanciesFull = withZeros(vacancies, "open", "closed");
        Map<String, Integer> applicationsFull = withZeros(applications,
                "proposed", "accepted", "rejected", "offer_confirmed", "started");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("vacancies", vacanciesFull);
        result.put("applications", applicationsFull);
        return result;
    }

    /** Количество предложений по каждой вакансии: recruiter — все, company — только свои. */
    public List<Map<String, Object>> proposalsByVacancy(Actor actor) {
        String companyId = actor.isRecruiter() ? null : actor.companyId();
        return repository.countProposalsByVacancy(companyId);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> castIntMap(Object value) {
        return value instanceof Map<?, ?> m ? (Map<String, Integer>) m : Map.of();
    }

    private static Map<String, Integer> withZeros(Map<String, Integer> source, String... keys) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String key : keys) {
            result.put(key, source.getOrDefault(key, 0));
        }
        return result;
    }
}