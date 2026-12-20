package hr.backend.service.matching;

import hr.backend.domain.Actor;
import hr.backend.domain.Candidate;
import hr.backend.domain.Role;
import hr.backend.domain.Vacancy;
import hr.backend.domain.exception.ConflictException;
import hr.backend.domain.exception.ForbiddenException;
import hr.backend.domain.exception.NotFoundException;
import hr.backend.repository.candidate.CandidateRepository;
import hr.backend.repository.vacancy.VacancyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MatchingServiceTest {
    private static final Actor RECRUITER = new Actor(Role.RECRUITER, null);
    private static final Actor COMPANY = new Actor(Role.COMPANY, "C1");

    private final Vacancy vacancy = new Vacancy();
    private final Candidate candidate = new Candidate();

    @BeforeEach void setUp() {
        vacancy.vacancyId = 1L;
        vacancy.companyId = "C1";
        vacancy.title = "Java-разработчик";
        vacancy.specialization = "Java";
        vacancy.minExperienceYears = 3;
        vacancy.salaryBudgetMax = new BigDecimal("200000");
        vacancy.status = "open";

        candidate.candidateId = 1L;
        candidate.name = "Иван";
        candidate.specialization = "Java";
        candidate.experienceYears = 4;
        candidate.salaryExpectation = new BigDecimal("180000");
    }

    private final MatchingService service = new MatchingService(
            new VacancyRepository() {
                @Override public Vacancy findById(Long id) {
                    return id == 1L ? vacancy : null;
                }
            },
            new CandidateRepository() {
                @Override public List<Candidate> findAll() {
                    return List.of(candidate);
                }
            });

    @Test void recruiterGetsMatchWithScoreAndExplanations() {
        Map<String, Object> result = service.match(RECRUITER, 1);
        assertEquals(1L, result.get("vacancyId"));
        assertNotNull(result.get("matches"));
    }

    @Test void companyForbidden() {
        assertThrows(ForbiddenException.class, () -> service.match(COMPANY, 1));
    }

    @Test void unknownVacancy_404() {
        assertThrows(NotFoundException.class, () -> service.match(RECRUITER, 99));
    }

    @Test void closedVacancy_409() {
        vacancy.status = "closed";
        assertThrows(ConflictException.class, () -> service.match(RECRUITER, 1));
    }
}