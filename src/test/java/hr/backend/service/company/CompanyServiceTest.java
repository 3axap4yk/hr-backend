package hr.backend.service.company;

import hr.backend.domain.exception.NotFoundException;
import hr.backend.repository.company.CompanyRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CompanyServiceTest {

    @Test void existingCompany_passes() {
        CompanyService svc = new CompanyService(
                new CompanyRepository() {
                    @Override public boolean exists(String companyId) {
                        return "C1".equals(companyId);
                    }
                });
        assertDoesNotThrow(() -> svc.requireExists("C1"));
    }

    @Test void unknownCompany_throws404() {
        CompanyService svc = new CompanyService(
                new CompanyRepository() {
                    @Override public boolean exists(String companyId) {
                        return false;
                    }
                });
        assertEquals(404, assertThrows(NotFoundException.class,
                () -> svc.requireExists("C9")).getStatus());
    }
}