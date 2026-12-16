package hr.backend.domain.validation;
import hr.backend.domain.*;
import hr.backend.domain.exception.BadRequestException;
import java.math.BigDecimal;
/** Проверка вводимых полей. Генерируемые ID при создании не требуются.
 * Существование компании проверяет вызывающий слой; здесь проверяется наличие companyId.
 */
public final class DomainValidator {
    private DomainValidator() {}
    public static void vacancy(Vacancy v) {
        required(v,"Vacancy"); text(v.companyId,"companyId"); text(v.title,"title");
        text(v.specialization,"specialization"); nonNegative(v.minExperienceYears,"minExperienceYears");
        positive(v.salaryBudgetMax,"salaryBudgetMax");
    }
    public static void candidate(Candidate c) {
        required(c,"Candidate"); text(c.name,"name"); text(c.specialization,"specialization");
        nonNegative(c.experienceYears,"experienceYears"); positive(c.salaryExpectation,"salaryExpectation");
    }
    public static void text(String s, String field) {
        if (s == null || s.isBlank()) throw new BadRequestException(field + " is required and must not be blank");
    }
    public static void required(Object value, String field) {
        if (value == null) throw new BadRequestException(field + " is required");
    }
    private static void nonNegative(Integer n, String field) {
        if (n == null || n < 0) throw new BadRequestException(field + " must be >= 0");
    }
    private static void positive(BigDecimal n, String field) {
        if (n == null || n.signum() <= 0) throw new BadRequestException(field + " must be > 0");
    }
    public static VacancyStatus vacancyStatus(String value) {
        required(value,"Vacancy status");
        try { return VacancyStatus.valueOf(value); }
        catch (IllegalArgumentException e) { throw new BadRequestException("Unknown vacancy status: " + value); }
    }
    public static ApplicationStatus applicationStatus(String value) {
        required(value,"Application status");
        try { return ApplicationStatus.valueOf(value); }
        catch (IllegalArgumentException e) { throw new BadRequestException("Unknown application status: " + value); }
    }
}
