package hr.backend.service.application;

import hr.backend.domain.*;
import hr.backend.domain.exception.*;
import hr.backend.repository.application.ApplicationHistoryRepository;
import hr.backend.repository.application.ApplicationRepository;
import hr.backend.repository.candidate.CandidateRepository;
import hr.backend.repository.relocation.RelocationChecklistRepository;
import hr.backend.repository.vacancy.VacancyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationServiceTest {
    private static final Actor RECRUITER = new Actor(Role.RECRUITER, null);
    private static final Actor OWNER = new Actor(Role.COMPANY, "C1");
    private static final Actor OTHER = new Actor(Role.COMPANY, "C2");
    private static final long VACANCY = 11, CANDIDATE = 22, APP = 33, ITEM = 444;

    private record Change(Long id, String from, String to, String role, String reason) {}

    private final Vacancy vacancy = new Vacancy();
    private final Application app = new Application();
    private final ChecklistItem item = new ChecklistItem();
    private final List<Change> changes = new ArrayList<>();
    private final List<Long> createdLists = new ArrayList<>();
    private final List<Map<String, Object>> history = List.of(Map.of("toStatus", "proposed"));
    private List<ChecklistItem> items = List.of();
    private List<Map<String, Object>> rows = List.of();
    private Application saved;
    private boolean duplicate;
    private boolean concurrentChange;
    private int updates;
    private int transactions;

    @BeforeEach void setUp() {
        vacancy.companyId = "C1";
        vacancy.status = "open";
        app.applicationId = APP;
        app.vacancyId = VACANCY;
        app.candidateId = CANDIDATE;
        app.status = "proposed";
        item.applicationId = APP;
        item.itemId = ITEM;
        item.completed = false;
    }

    private final ApplicationService service = new ApplicationService(
            new ApplicationRepository() {
                @Override public Application findById(Long id) {
                    return id == APP ? app : null;
                }

                @Override public boolean existsByVacancyAndCandidate(Long vacancyId, Long candidateId) {
                    assertEquals(VACANCY, vacancyId);
                    assertEquals(CANDIDATE, candidateId);
                    return duplicate;
                }

                @Override public void save(Connection conn, Application application) {
                    assertNull(saved);
                    application.applicationId = APP;
                    saved = application;
                }

                @Override public int updateStatusIfCurrent(Connection conn, Long id, String from, String to) {
                    assertEquals(APP, id);
                    assertEquals(app.status, from);
                    updates++;
                    if (concurrentChange) return 0;
                    app.status = to;
                    return 1;
                }

                @Override public List<Map<String, Object>> findForCsvByVacancyId(Long id) {
                    assertEquals(VACANCY, id);
                    return rows;
                }
            },
            new ApplicationHistoryRepository() {
                @Override public void save(Connection conn, Long id, String from, String to,
                                           String role, String reason) {
                    changes.add(new Change(id, from, to, role, reason));
                }

                @Override public List<Map<String, Object>> findByApplicationId(Long id) {
                    assertEquals(APP, id);
                    return history;
                }
            },
            new RelocationChecklistRepository() {
                @Override public void createDefaultItems(Connection conn, Long id) {
                    createdLists.add(id);
                }

                @Override public List<ChecklistItem> findByApplicationId(Long id) {
                    assertEquals(APP, id);
                    return items;
                }

                @Override public ChecklistItem findByApplicationAndItem(Long appId, Long itemId) {
                    assertEquals(APP, appId);
                    return items.stream()
                            .filter(i -> i.itemId != null && i.itemId.equals(itemId))
                            .findFirst()
                            .orElse(null);
                }

                @Override public ChecklistItem markCompleted(Long id, Long itemId) {
                    assertEquals(APP, id);
                    assertEquals(ITEM, itemId);
                    item.completed = true;
                    return item;
                }
            },
            new VacancyRepository() {
                @Override public Vacancy findById(Long id) {
                    return id == VACANCY ? vacancy : null;
                }
            },
            new CandidateRepository() {
                @Override public Candidate findById(Long id) {
                    return id == CANDIDATE ? new Candidate() : null;
                }
            },
            work -> {
                transactions++;
                // Подставные репозитории не используют JDBC. Ошибки сервиса должны выйти наружу.
                try {
                    work.execute(null);
                } catch (java.sql.SQLException e) {
                    throw new AssertionError(e);
                }
            });

    @Test void proposalSavesPairAndRecordsGeneratedId() {
        assertEquals(Map.of("applicationId", APP, "vacancyId", VACANCY, "candidateId", CANDIDATE,
                "status", "proposed"), service.propose(RECRUITER, VACANCY, CANDIDATE));
        assertEquals(VACANCY, saved.vacancyId);
        assertEquals(CANDIDATE, saved.candidateId);
        assertEquals("proposed", saved.status);
        assertEquals(List.of(new Change(APP, null, "proposed", "recruiter", null)), changes);
        assertEquals(1, transactions);
        assertTrue(createdLists.isEmpty());
    }

    @Test void proposalRequiresExistingVacancyAndCandidate() {
        assertThrows(BadRequestException.class, () -> service.propose(RECRUITER, VACANCY, null));
        assertThrows(NotFoundException.class, () -> service.propose(RECRUITER, 99, CANDIDATE));
        assertThrows(NotFoundException.class, () -> service.propose(RECRUITER, VACANCY, 99L));
        assertEquals(0, transactions);
    }

    @Test void companyCannotPropose() {
        assertThrows(ForbiddenException.class, () -> service.propose(OWNER, VACANCY, CANDIDATE));
        assertEquals(0, transactions);
    }

    @Test void duplicateProposalDoesNotWrite() {
        duplicate = true;
        assertThrows(ConflictException.class, () -> service.propose(RECRUITER, VACANCY, CANDIDATE));
        assertEquals(0, transactions);
    }

    @Test void closedVacancyBlocksProposalAndTransition() {
        vacancy.status = "closed";
        assertThrows(ConflictException.class, () -> service.propose(RECRUITER, VACANCY, CANDIDATE));
        assertThrows(ConflictException.class, () -> service.accept(OWNER, APP));
        assertEquals(0, transactions);
    }

    @Test void hiringRecordsEachTransitionAndCreatesChecklistOnlyOnce() {
        assertEquals(Map.of("applicationId", APP, "status", "accepted"), service.accept(OWNER, APP));
        assertTrue(createdLists.isEmpty());
        assertEquals(Map.of("applicationId", APP, "status", "offer_confirmed"), service.confirmOffer(OWNER, APP));
        assertEquals(List.of(APP), createdLists);
        assertThrows(ConflictException.class, () -> service.confirmOffer(OWNER, APP));
        assertEquals(Map.of("applicationId", APP, "status", "started"), service.start(RECRUITER, APP));
        assertEquals("started", app.status);
        assertEquals(3, transactions);
        assertEquals(3, updates);
        assertEquals(List.of(APP), createdLists);
        assertEquals(List.of(new Change(APP, "proposed", "accepted", "company", null),
                new Change(APP, "accepted", "offer_confirmed", "company", null),
                new Change(APP, "offer_confirmed", "started", "recruiter", null)), changes);
    }

    @Test void rejectionStoresReasonInHistory() {
        String reason = "Недостаточно опыта";
        assertEquals(Map.of("applicationId", APP, "status", "rejected"), service.reject(OWNER, APP, reason));
        assertEquals("rejected", app.status);
        assertEquals(List.of(new Change(APP, "proposed", "rejected", "company", reason)), changes);
        assertTrue(createdLists.isEmpty());
    }

    @Test void rejectionRequiresReason() {
        assertThrows(BadRequestException.class, () -> service.reject(OWNER, APP, "  "));
        assertThrows(BadRequestException.class, () -> service.reject(OWNER, APP, null));
        assertEquals(0, transactions);
    }

    @Test void lostUpdateDoesNotCreateHistoryOrChecklist() {
        app.status = "accepted";
        concurrentChange = true;
        assertThrows(ConflictException.class, () -> service.confirmOffer(OWNER, APP));
        assertEquals(1, updates);
        assertTrue(changes.isEmpty());
        assertTrue(createdLists.isEmpty());
    }

    @Test void transitionsCheckRoleAndOwnershipBeforeWriting() {
        assertThrows(ForbiddenException.class, () -> service.accept(OTHER, APP));
        assertThrows(ForbiddenException.class, () -> service.reject(RECRUITER, APP, "Причина"));
        app.status = "accepted";
        assertThrows(ForbiddenException.class, () -> service.confirmOffer(OTHER, APP));
        app.status = "offer_confirmed";
        assertThrows(ForbiddenException.class, () -> service.start(OWNER, APP));
        assertEquals(0, transactions);
    }

    @Test void transitionRequiresExistingApplicationAndVacancy() {
        assertThrows(NotFoundException.class, () -> service.accept(OWNER, 99));
        app.vacancyId = 99L;
        assertThrows(NotFoundException.class, () -> service.accept(OWNER, APP));
        assertEquals(0, transactions);
    }

    @Test void historyIsVisibleToRecruiterAndOwner() {
        assertEquals(history, service.history(RECRUITER, APP));
        assertEquals(history, service.history(OWNER, APP));
        assertThrows(ForbiddenException.class, () -> service.history(OTHER, APP));
        assertThrows(NotFoundException.class, () -> service.history(RECRUITER, 99));
    }

    @Test void recruiterCanReadAndCompleteItemAfterVacancyCloses() {
        vacancy.status = "closed";
        app.status = "started";
        items = List.of(item);
        assertEquals(items, service.checklist(RECRUITER, APP));
        assertTrue(service.completeChecklistItem(RECRUITER, APP, ITEM).completed);
    }

    @Test void companyCannotReadOrCompleteChecklist() {
        items = List.of(item);
        assertThrows(ForbiddenException.class, () -> service.checklist(OWNER, APP));
        assertThrows(ForbiddenException.class, () -> service.completeChecklistItem(OWNER, APP, ITEM));
        assertFalse(item.completed);
    }

    @Test void missingApplicationDiffersFromMissingChecklist() {
        assertThrows(NotFoundException.class, () -> service.checklist(RECRUITER, 99));
        assertThrows(NotFoundException.class, () -> service.completeChecklistItem(RECRUITER, 99, ITEM));
        assertThrows(ConflictException.class, () -> service.checklist(RECRUITER, APP));
        assertThrows(ConflictException.class, () -> service.completeChecklistItem(RECRUITER, APP, ITEM));
    }

    @Test void foreignItemIsNotUpdated() {
        items = List.of(item);
        assertThrows(NotFoundException.class, () -> service.completeChecklistItem(RECRUITER, APP, 999));
        assertFalse(item.completed);
    }

    @Test void csvEscapesNamesAndKeepsEmptyFields() {
        String header = "applicationId,candidateId,candidateName,specialization,experienceYears,salaryExpectation,status\n";
        assertEquals(header, service.vacancyApplicationsCsv(RECRUITER, VACANCY));
        rows = List.of(Map.of("applicationId", APP, "candidateId", CANDIDATE,
                "candidateName", "Иван, \"Иванов\"", "candidateSpecialization", "Java\nSQL",
                "candidateExperience", 3, "status", "proposed"));
        assertEquals(header + "33,22,\"Иван, \"\"Иванов\"\"\",\"Java\nSQL\",3,,proposed\n",
                service.vacancyApplicationsCsv(OWNER, VACANCY));
    }

    @Test void csvRequiresAccessibleVacancy() {
        assertThrows(ForbiddenException.class, () -> service.vacancyApplicationsCsv(OTHER, VACANCY));
        assertThrows(NotFoundException.class, () -> service.vacancyApplicationsCsv(RECRUITER, 99));
    }
}