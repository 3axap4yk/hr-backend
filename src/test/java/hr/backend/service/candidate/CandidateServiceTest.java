package hr.backend.service.candidate;

import hr.backend.domain.*;
import hr.backend.domain.exception.*;
import hr.backend.repository.application.ApplicationRepository;
import hr.backend.repository.candidate.CandidateRepository;
import hr.backend.repository.vacancy.VacancyRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CandidateServiceTest {
    private final Candidate candidate = new Candidate();
    private boolean missing;
    private final List<Vacancy> vacancies = new ArrayList<>();
    private final List<Long> checkedVacancies = new ArrayList<>();
    private final CandidateService service = new CandidateService(
            new CandidateRepository() {
                @Override public Candidate findById(Long id) {
                    assertEquals(7L, id);
                    return missing ? null : candidate;
                }
            },
            new VacancyRepository() {
                @Override public List<Vacancy> findAll() { return vacancies; }
            },
            new ApplicationRepository() {
                @Override public boolean existsByVacancyAndCandidate(Long vacancyId, Long candidateId) {
                    assertEquals(7L, candidateId);
                    checkedVacancies.add(vacancyId);
                    return vacancyId == 2L;
                }
            });

    private void vacancy(long id, String companyId, String status) {
        Vacancy v = new Vacancy();
        v.vacancyId = id;
        v.companyId = companyId;
        v.status = status;
        vacancies.add(v);
    }

    @Test void recruiterSeesCandidateWithoutCheckingApplications() {
        assertSame(candidate, service.getCandidate(new Actor(Role.RECRUITER, null), 7));
        assertTrue(checkedVacancies.isEmpty());
    }

    @Test void companySeesCandidateProposedToItsClosedVacancy() {
        vacancy(1, "C2", "open");
        vacancy(3, "C1", "open");
        vacancy(2, "C1", "closed");
        assertSame(candidate, service.getCandidate(new Actor(Role.COMPANY, "C1"), 7));
        assertEquals(List.of(3L, 2L), checkedVacancies);
    }

    @Test void proposalToAnotherCompanyDoesNotGrantAccess() {
        vacancy(2, "C2", "open");
        vacancy(3, "C1", "open");
        assertEquals(403, assertThrows(ForbiddenException.class,
                () -> service.getCandidate(new Actor(Role.COMPANY, "C1"), 7)).getStatus());
        assertEquals(List.of(3L), checkedVacancies);
    }

    @Test void companyWithoutVacanciesCannotSeeCandidate() {
        assertThrows(ForbiddenException.class,
                () -> service.getCandidate(new Actor(Role.COMPANY, "C1"), 7));
    }

    @Test void missingCandidateReturns404BeforeCompanyAccessCheck() {
        missing = true;
        for (Actor actor : List.of(new Actor(Role.RECRUITER, null), new Actor(Role.COMPANY, "C1"))) {
            assertEquals(404, assertThrows(NotFoundException.class,
                    () -> service.getCandidate(actor, 7)).getStatus());
        }
        assertTrue(checkedVacancies.isEmpty());
    }

    @Test void missingActorOrRoleCannotReadCandidate() {
        assertThrows(ForbiddenException.class, () -> service.getCandidate(null, 7));
        assertThrows(ForbiddenException.class, () -> service.getCandidate(new Actor(null, "C1"), 7));
    }
}