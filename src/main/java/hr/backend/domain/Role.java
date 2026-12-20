package hr.backend.domain;

import hr.backend.domain.exception.BadRequestException;

import java.util.Locale;

public enum Role {
    RECRUITER("recruiter"),
    COMPANY("company");

    private final String value;

    Role(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Role fromHeader(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BadRequestException("Не указана роль (recruiter или company)");
        }
        String v = raw.trim().toLowerCase(Locale.ROOT);
        for (Role role : values()) {
            if (role.value.equals(v)) {
                return role;
            }
        }
        throw new BadRequestException("Неизвестная роль: " + raw + " (допустимо recruiter или company)");
    }
}