package hr.backend.domain;

import hr.backend.domain.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RoleTest {

    @Test
    void parsesRecruiterAndCompany() {
        assertEquals(Role.RECRUITER, Role.fromHeader("recruiter"));
        assertEquals(Role.COMPANY, Role.fromHeader("company"));
    }

    @Test
    void ignoresCaseAndWhitespace() {
        assertEquals(Role.COMPANY, Role.fromHeader("  COMPANY  "));
        assertEquals(Role.RECRUITER, Role.fromHeader("Recruiter"));
    }

    @Test
    void rejectsUnknownRole() {
        for (String raw : new String[]{null, "", "  ", "admin", "recruiter2"}) {
            assertThrows(BadRequestException.class, () -> Role.fromHeader(raw));
        }
    }

    @Test
    void badRequestHas400Status() {
        assertEquals(400, assertThrows(BadRequestException.class,
                () -> Role.fromHeader("unknown")).getStatus());
    }
}