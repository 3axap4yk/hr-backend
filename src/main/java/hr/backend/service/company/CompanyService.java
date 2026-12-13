package hr.backend.service.company;

import hr.backend.domain.exception.NotFoundException;
import hr.backend.repository.company.CompanyRepository;

public class CompanyService {

    private final CompanyRepository repository = new CompanyRepository();

    public void requireExists(String companyId) {
        if (!repository.exists(companyId)) {
            throw new NotFoundException("Компания не найдена: " + companyId);
        }
    }
}
