package hr.backend.service.analytics;

import hr.backend.domain.Actor;
import hr.backend.domain.Role;
import hr.backend.repository.analytics.AnalyticsRepository;
import hr.backend.repository.analytics.AnalyticsRepository.CompanyAnalytics;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsServiceTest {
    private static final Actor RECRUITER = new Actor(Role.RECRUITER, null);
    private static final Actor COMPANY = new Actor(Role.COMPANY, "C1");

    private final AnalyticsService recruiterService = new AnalyticsService(
            new AnalyticsRepository() {
                @Override public Map<String, Integer> countVacanciesByStatus() {
                    return Map.of("open", 2, "closed", 1);
                }

                @Override public Map<String, Integer> countApplicationsByStatus() {
                    return Map.of("proposed", 3, "started", 1);
                }
            });

    private final AnalyticsService companyService = new AnalyticsService(
            new AnalyticsRepository() {
                @Override public CompanyAnalytics analyticsForCompany(String companyId) {
                    assertEquals("C1", companyId);
                    return new CompanyAnalytics(
                            Map.of("open", 1),
                            Map.of("proposed", 1, "rejected", 2));
                }
            });

    @Test void recruiterSummary_fillsZerosForMissingStatuses() {
        Map<String, Object> summary = recruiterService.summary(RECRUITER);
        @SuppressWarnings("unchecked")
        Map<String, Integer> vacancies = (Map<String, Integer>) summary.get("vacancies");
        @SuppressWarnings("unchecked")
        Map<String, Integer> applications = (Map<String, Integer>) summary.get("applications");

        assertEquals(2, vacancies.get("open"));
        assertEquals(1, vacancies.get("closed"));

        assertEquals(3, applications.get("proposed"));
        assertEquals(0, applications.get("accepted"));
        assertEquals(0, applications.get("rejected"));
        assertEquals(0, applications.get("offer_confirmed"));
        assertEquals(1, applications.get("started"));
    }

    @Test void companySummary_usesCompanyScopedData() {
        Map<String, Object> summary = companyService.summary(COMPANY);
        @SuppressWarnings("unchecked")
        Map<String, Integer> vacancies = (Map<String, Integer>) summary.get("vacancies");
        @SuppressWarnings("unchecked")
        Map<String, Integer> applications = (Map<String, Integer>) summary.get("applications");

        assertEquals(1, vacancies.get("open"));
        assertEquals(0, vacancies.get("closed"));

        assertEquals(1, applications.get("proposed"));
        assertEquals(0, applications.get("accepted"));
        assertEquals(2, applications.get("rejected"));
        assertEquals(0, applications.get("offer_confirmed"));
        assertEquals(0, applications.get("started"));
    }

    @Test void proposalsByVacancy_passesScopeToRepository() {
        AnalyticsService svc = new AnalyticsService(
                new AnalyticsRepository() {
                    @Override public List<Map<String, Object>> countProposalsByVacancy(String companyId) {
                        return List.of(Map.of("vacancyId", 1, "title", "V1",
                                "companyId", companyId == null ? "ALL" : companyId, "proposals", 2));
                    }
                });
        List<Map<String, Object>> recruiterResult = svc.proposalsByVacancy(RECRUITER);
        List<Map<String, Object>> companyResult = svc.proposalsByVacancy(COMPANY);
        assertEquals("ALL", recruiterResult.get(0).get("companyId"));
        assertEquals("C1", companyResult.get(0).get("companyId"));
    }
}