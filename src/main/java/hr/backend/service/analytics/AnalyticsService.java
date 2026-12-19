package hr.backend.service.analytics;

import hr.backend.domain.Actor;
import hr.backend.repository.analytics.AnalyticsRepository;
import hr.backend.repository.analytics.AnalyticsRepository.CompanyAnalytics;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsService {

    private final AnalyticsRepository repository;

    public AnalyticsService() {
        this(new AnalyticsRepository());
    }

    AnalyticsService(AnalyticsRepository repository) {
        this.repository = repository;
    }

    /** Сводка: recruiter — по всем данным, company — только по своим вакансиям и кандидатурам. */
    public Map<String, Object> summary(Actor actor) {
        Map<String, Integer> vacancies;
        Map<String, Integer> applications;

        if (actor.isRecruiter()) {
            vacancies = repository.countVacanciesByStatus();
            applications = repository.countApplicationsByStatus();
        } else {
            CompanyAnalytics scoped = repository.analyticsForCompany(actor.companyId());
            vacancies = scoped.vacancies();
            applications = scoped.applications();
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

    private static Map<String, Integer> withZeros(Map<String, Integer> source, String... keys) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String key : keys) {
            result.put(key, source.getOrDefault(key, 0));
        }
        return result;
    }
}