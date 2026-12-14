package hr.backend.api.common;

import com.sun.net.httpserver.HttpExchange;
import hr.backend.domain.Actor;
import hr.backend.domain.Role;
import hr.backend.domain.exception.BadRequestException;
import hr.backend.service.company.CompanyService;

public class ActorResolver {

    private final CompanyService companyService;

    public ActorResolver(CompanyService companyService) {
        this.companyService = companyService;
    }

    public Actor resolve(HttpExchange exchange) {
        String roleHeader = exchange.getRequestHeaders().getFirst("X-Role");
        if (roleHeader == null || roleHeader.isBlank()) {
            throw new BadRequestException("Не указан заголовок X-Role (recruiter или company)");
        }
        Role role = Role.fromHeader(roleHeader);

        if (role == Role.RECRUITER) {
            return new Actor(Role.RECRUITER, null);
        }

        String companyId = exchange.getRequestHeaders().getFirst("X-Company-Id");
        if (companyId == null || companyId.isBlank()) {
            throw new BadRequestException("Для роли company нужен заголовок X-Company-Id");
        }
        companyId = companyId.trim();
        companyService.requireExists(companyId);
        return new Actor(Role.COMPANY, companyId);
    }
}