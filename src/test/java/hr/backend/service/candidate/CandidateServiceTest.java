package hr.backend.service.candidate;

import hr.backend.domain.*;
import hr.backend.domain.exception.*;
import hr.backend.repository.candidate.CandidateRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CandidateServiceTest {
    private final Candidate candidate = new Candidate();
    private boolean missing;
    private boolean inCompany;
    private Long lastCandidateId;
    private String lastCompanyId;
    private boolean checked;

    private final CandidateService service = new CandidateService(
            new CandidateRepository() {
                @Override public Candidate findById(Long id) {
                    lastCandidateId = id;
                    return missing ? null : candidate;
                }

                @Override public boolean existsCandidateInCompany(Long candidateId, String companyId) {
                    checked = true;
                    lastCandidateId = candidateId;
                    lastCompanyId = companyId;
                    return inCompany;
                }

                @Override public List<Candidate> findAll() {
                    return List.of(candidate);
                }
            });

    @Test void recruiterSeesCandidateWithoutCheckingApplications() {
        assertSame(candidate, service.getCandidate(new Actor(Role.RECRUITER, null), 7));
        assertFalse(checked, "Для рекрутера проверка компании не должна выполняться");
        assertEquals(7L, lastCandidateId);
    }

    @Test void companySeesCandidateProposedToItsVacancy() {
        inCompany = true;
        assertSame(candidate, service.getCandidate(new Actor(Role.COMPANY, "C1"), 7));
        assertTrue(checked);
        assertEquals(7L, lastCandidateId);
        assertEquals("C1", lastCompanyId);
    }

    @Test void companyCannotSeeCandidateNotProposedToIt() {
        inCompany = false;
        assertEquals(403, assertThrows(ForbiddenException.class,
                () -> service.getCandidate(new Actor(Role.COMPANY, "C1"), 7)).getStatus());
        assertTrue(checked);
    }

    @Test void missingCandidateReturns404BeforeCompanyAccessCheck() {
        missing = true;
        for (Actor actor : List.of(new Actor(Role.RECRUITER, null), new Actor(Role.COMPANY, "C1"))) {
            assertEquals(404, assertThrows(NotFoundException.class,
                    () -> service.getCandidate(actor, 7)).getStatus());
        }
        assertFalse(checked, "При отсутствии кандидата проверка компании не выполняется");
    }

    @Test void missingActorOrRoleCannotReadCandidate() {
        assertThrows(ForbiddenException.class, () -> service.getCandidate(null, 7));
        assertThrows(ForbiddenException.class, () -> service.getCandidate(new Actor(null, "C1"), 7));
    }
}