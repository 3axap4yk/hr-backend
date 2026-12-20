package hr.backend.service.company;

import hr.backend.domain.exception.NotFoundException;
import hr.backend.repository.company.CompanyRepository;

public class CompanyService {

    private final CompanyRepository repository;

    public CompanyService() {
        this(new CompanyRepository());
    }

    CompanyService(CompanyRepository repository) {
        this.repository = repository;
    }

    public void requireExists(String companyId) {
        if (!repository.exists(companyId)) {
            throw new NotFoundException("Компания не найдена: " + companyId);
        }
    }
}