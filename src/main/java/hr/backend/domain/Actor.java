package hr.backend.domain;

import hr.backend.domain.exception.ForbiddenException;

public final class Actor {

    private final Role role;
    private final String companyId;

    public Actor(Role role, String companyId) {
        this.role = role;
        this.companyId = companyId;
    }

    public Role role() {
        return role;
    }

    /** id компании; у рекрутера null. */
    public String companyId() {
        return companyId;
    }

    public boolean isRecruiter() {
        return role == Role.RECRUITER;
    }

    public boolean isCompany() {
        return role == Role.COMPANY;
    }

    /** Бросает 403, если действие доступно другой роли. */
    public void requireRole(Role required) {
        if (role != required) {
            throw new ForbiddenException("Действие доступно только роли " + required.value());
        }
    }
}