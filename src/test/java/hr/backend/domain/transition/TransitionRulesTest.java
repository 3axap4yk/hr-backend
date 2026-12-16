package hr.backend.domain.transition;

import hr.backend.domain.*;
import hr.backend.domain.exception.*;
import org.junit.jupiter.api.*;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static hr.backend.domain.transition.TransitionRules.*;

class TransitionRulesTest {
    private Vacancy vacancy() {
        Vacancy v = new Vacancy();
        v.status = "open";
        v.companyId = "C1";
        return v;
    }

    private Actor recruiter() { return new Actor(Role.RECRUITER, null); }
    private Actor company(String id) { return new Actor(Role.COMPANY, id); }

    private Actor actor(ApplicationStatus to) {
        return to == ApplicationStatus.accepted || to == ApplicationStatus.rejected
                || to == ApplicationStatus.offer_confirmed ? company("C1") : recruiter();
    }

    @TestFactory Stream<DynamicTest> allStatusPairs() {
        Set<String> allowed = Set.of("proposed:accepted", "proposed:rejected",
                "accepted:offer_confirmed", "offer_confirmed:started");
        return Arrays.stream(ApplicationStatus.values()).flatMap(from ->
                Arrays.stream(ApplicationStatus.values()).map(to ->
                        DynamicTest.dynamicTest(from + " -> " + to, () -> {
                            Vacancy v = vacancy();
                            if (allowed.contains(from + ":" + to)) {
                                assertEquals(new Decision(to), transition(v, from, to, actor(to), "Причина"));
                            } else {
                                assertThrows(ConflictException.class,
                                        () -> transition(v, from, to, actor(to), "Причина"));
                            }
                            assertEquals("open", v.status);
                        })));
    }

    @Test void proposeAndClose() {
        Vacancy v = vacancy();
        assertEquals(new Decision(ApplicationStatus.proposed), propose(v, recruiter(), false));
        assertThrows(ConflictException.class, () -> propose(v, recruiter(), true));
        assertThrows(ForbiddenException.class, () -> propose(v, company("C1"), false));
        assertThrows(ForbiddenException.class, () -> propose(v, null, false));
        assertEquals(VacancyStatus.closed, close(v, recruiter(), true));
        assertEquals("open", v.status);
        assertThrows(ConflictException.class, () -> close(v, recruiter(), false));
        assertThrows(ForbiddenException.class, () -> close(v, company("C1"), true));
    }

    @TestFactory Stream<DynamicTest> wrongRolesForAllowedActions() {
        return Stream.of(new ApplicationStatus[]{ApplicationStatus.proposed, ApplicationStatus.accepted},
                        new ApplicationStatus[]{ApplicationStatus.proposed, ApplicationStatus.rejected},
                        new ApplicationStatus[]{ApplicationStatus.accepted, ApplicationStatus.offer_confirmed},
                        new ApplicationStatus[]{ApplicationStatus.offer_confirmed, ApplicationStatus.started})
                .map(pair -> DynamicTest.dynamicTest("wrong role for " + pair[1], () -> {
                    Actor wrong = actor(pair[1]).isCompany() ? recruiter() : company("C1");
                    assertThrows(ForbiddenException.class,
                            () -> transition(vacancy(), pair[0], pair[1], wrong, "Причина"));
                    assertThrows(ForbiddenException.class,
                            () -> transition(vacancy(), pair[0], pair[1], null, "Причина"));
                }));
    }

    @Test void ownerRequiredForEveryCompanyActionIncludingRepeat() {
        for (ApplicationStatus to : List.of(ApplicationStatus.accepted, ApplicationStatus.rejected,
                ApplicationStatus.offer_confirmed)) {
            ApplicationStatus from = to == ApplicationStatus.offer_confirmed
                    ? ApplicationStatus.accepted : ApplicationStatus.proposed;
            for (String id : new String[]{null, "", " ", "C2"}) {
                assertThrows(ForbiddenException.class,
                        () -> transition(vacancy(), from, to, company(id), "Причина"));
            }
        }
        assertThrows(ForbiddenException.class, () -> transition(vacancy(),
                ApplicationStatus.offer_confirmed, ApplicationStatus.offer_confirmed, company("C2"), null));
    }

    @Test void rejectionReasonRequired() {
        for (String reason : new String[]{null, "", " \t\n"}) {
            assertThrows(BadRequestException.class, () -> transition(vacancy(),
                    ApplicationStatus.proposed, ApplicationStatus.rejected, company("C1"), reason));
        }
    }

    @TestFactory Stream<DynamicTest> closedBlocksAllStatusPairs() {
        return Arrays.stream(ApplicationStatus.values()).flatMap(from ->
                Arrays.stream(ApplicationStatus.values()).map(to ->
                        DynamicTest.dynamicTest("closed " + from + " -> " + to, () -> {
                            Vacancy v = vacancy();
                            v.status = "closed";
                            assertThrows(ConflictException.class,
                                    () -> transition(v, from, to, actor(to), "Причина"));
                            assertEquals("closed", v.status);
                        })));
    }

    @Test void closedBlocksProposalAndClosing() {
        Vacancy v = vacancy();
        v.status = "closed";
        assertThrows(ConflictException.class, () -> propose(v, recruiter(), false));
        assertThrows(ConflictException.class, () -> close(v, recruiter(), true));
    }

    @Test void missingStatusesAndVacancyAreInputErrors() {
        assertThrows(BadRequestException.class, () -> propose(null, recruiter(), false));
        assertThrows(BadRequestException.class,
                () -> transition(vacancy(), null, ApplicationStatus.started, recruiter(), null));
        assertThrows(BadRequestException.class,
                () -> transition(vacancy(), ApplicationStatus.proposed, null, recruiter(), null));
    }

    @Test void errorsExposeApiStatusCodesIncludingRepeatedOffer() {
        assertEquals(400, assertThrows(BadRequestException.class, () -> transition(vacancy(),
                ApplicationStatus.proposed, ApplicationStatus.rejected, company("C1"), " ")).getStatus());
        assertEquals(403, assertThrows(ForbiddenException.class,
                () -> propose(vacancy(), company("C1"), false)).getStatus());
        assertEquals(409, assertThrows(ConflictException.class, () -> transition(vacancy(),
                ApplicationStatus.offer_confirmed, ApplicationStatus.offer_confirmed, company("C1"), null)).getStatus());
    }
}
