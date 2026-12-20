package hr.backend.service.vacancy;

import hr.backend.domain.Actor;
import hr.backend.domain.Role;
import hr.backend.domain.Vacancy;
import hr.backend.domain.exception.BadRequestException;
import hr.backend.domain.exception.ConflictException;
import hr.backend.domain.exception.ForbiddenException;
import hr.backend.domain.exception.NotFoundException;
import hr.backend.repository.application.ApplicationRepository;
import hr.backend.repository.vacancy.VacancyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class VacancyServiceTest {
    private static final Actor COMPANY = new Actor(Role.COMPANY, "C1");
    private static final Actor OTHER_COMPANY = new Actor(Role.COMPANY, "C2");
    private static final Actor RECRUITER = new Actor(Role.RECRUITER, null);

    private final Vacancy vacancy = new Vacancy();
    private Vacancy saved;
    private boolean hasStarted;
    private boolean updateStatusAffected;
    private boolean lockedVacancyExists;
    private int updateStatusCalls;

    @BeforeEach void setUp() {
        vacancy.vacancyId = 1L;
        vacancy.companyId = "C1";
        vacancy.title = "Java-разработчик";
        vacancy.specialization = "Java";
        vacancy.minExperienceYears = 3;
        vacancy.salaryBudgetMax = new BigDecimal("200000");
        vacancy.status = "open";
        saved = null;
        hasStarted = false;
        updateStatusAffected = true;
        lockedVacancyExists = true;
        updateStatusCalls = 0;
    }

    private final VacancyService service = new VacancyService(
            new VacancyRepository() {
                @Override public Vacancy findById(Long id) {
                    return id == 1L ? vacancy : null;
                }

                @Override public Vacancy findByIdForUpdate(java.sql.Connection conn, Long id) {
                    return lockedVacancyExists && id == 1L ? vacancy : null;
                }

                @Override public void save(Vacancy v) {
                    v.vacancyId = 10L;
                    saved = v;
                }

                @Override public boolean hasStartedApplication(Long vacancyId) {
                    return hasStarted;
                }

                @Override public int updateStatusIfCurrent(java.sql.Connection conn, Long vacancyId,
                                                           String expectedStatus, String newStatus) {
                    updateStatusCalls++;
                    if (!updateStatusAffected) return 0;
                    vacancy.status = newStatus;
                    return 1;
                }

                @Override public List<Vacancy> findAll() {
                    return List.of(vacancy);
                }
            },
            new ApplicationRepository() {
                @Override public List<Map<String, Object>> findDetailedByVacancyId(Long id) {
                    return List.of();
                }
            },
            // Мок транзакции: не открывает соединение с БД, просто выполняет работу.
            work -> {
                try {
                    return work.execute(null);
                } catch (java.sql.SQLException e) {
                    throw new AssertionError(e);
                }
            });

    @Test void companyCreatesVacancy_trimsFields_setsOpenAndOwner() {
        Vacancy input = new Vacancy();
        input.title = "  DevOps  ";
        input.specialization = "  DevOps  ";
        input.minExperienceYears = 2;
        input.salaryBudgetMax = new BigDecimal("250000");

        Vacancy result = service.createVacancy(COMPANY, input);

        assertEquals("C1", result.companyId);
        assertEquals("DevOps", result.title);
        assertEquals("DevOps", result.specialization);
        assertEquals("open", result.status);
        assertNotNull(saved);
        assertEquals(10L, result.vacancyId);
    }

    @Test void recruiterCannotCreateVacancy() {
        Vacancy input = new Vacancy();
        input.title = "X";
        input.specialization = "Java";
        input.minExperienceYears = 1;
        input.salaryBudgetMax = BigDecimal.ONE;

        assertThrows(ForbiddenException.class, () -> service.createVacancy(RECRUITER, input));
    }

    @Test void invalidInput_rejectedBeforeSave() {
        assertInvalid(v -> v.title = " ");
        assertInvalid(v -> v.specialization = "");
        assertInvalid(v -> v.minExperienceYears = null);
        assertInvalid(v -> v.minExperienceYears = -1);
        assertInvalid(v -> v.salaryBudgetMax = null);
        assertInvalid(v -> v.salaryBudgetMax = BigDecimal.ZERO);
        assertInvalid(v -> v.salaryBudgetMax = new BigDecimal("-0.01"));
        assertThrows(BadRequestException.class, () -> service.createVacancy(COMPANY, null));
    }

    private void assertInvalid(java.util.function.Consumer<Vacancy> mutator) {
        Vacancy input = new Vacancy();
        input.title = "X";
        input.specialization = "Java";
        input.minExperienceYears = 1;
        input.salaryBudgetMax = BigDecimal.ONE;
        mutator.accept(input);
        assertThrows(BadRequestException.class, () -> service.createVacancy(COMPANY, input));
    }

    @Test void recruiterSeesAllVacancies_companySeesOwn() {
        assertEquals(1, service.getVacancies(RECRUITER).size());
        assertEquals(1, service.getVacancies(COMPANY).size());
        assertEquals(0, service.getVacancies(OTHER_COMPANY).size());
    }

    @Test void vacancyCard_unknownOrForeign_rejected() {
        assertThrows(NotFoundException.class, () -> service.getVacancyCard(RECRUITER, 99));
        assertThrows(ForbiddenException.class, () -> service.getVacancyCard(OTHER_COMPANY, 1));
        Map<String, Object> card = service.getVacancyCard(RECRUITER, 1);
        assertEquals("Java-разработчик", card.get("title"));
        assertTrue(card.containsKey("applications"));
    }

    @Test void closeVacancy_happyPath() {
        hasStarted = true;
        Map<String, Object> result = service.closeVacancy(RECRUITER, 1);
        assertEquals("closed", result.get("status"));
        assertEquals("closed", vacancy.status);
        assertEquals(1, updateStatusCalls);
    }

    @Test void closeVacancy_withoutStarted_409() {
        hasStarted = false;
        assertThrows(ConflictException.class, () -> service.closeVacancy(RECRUITER, 1));
        assertEquals(0, updateStatusCalls);
    }

    @Test void closeVacancy_companyForbidden_403() {
        hasStarted = true;
        assertThrows(ForbiddenException.class, () -> service.closeVacancy(COMPANY, 1));
        assertEquals(0, updateStatusCalls);
    }

    @Test void closeVacancy_unknown_404() {
        assertThrows(NotFoundException.class, () -> service.closeVacancy(RECRUITER, 99));
    }

    @Test void closeVacancy_lostUpdate_409() {
        hasStarted = true;
        updateStatusAffected = false;
        assertThrows(ConflictException.class, () -> service.closeVacancy(RECRUITER, 1));
        assertEquals(1, updateStatusCalls);
    }
}