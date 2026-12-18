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
        required(v,"Вакансия"); text(v.companyId,"Идентификатор компании"); text(v.title,"Название вакансии");
        text(v.specialization,"Специализация"); nonNegative(v.minExperienceYears,"Минимальный опыт");
        positive(v.salaryBudgetMax,"Максимальный зарплатный бюджет");
    }
    public static void candidate(Candidate c) {
        required(c,"Кандидат"); text(c.name,"Имя кандидата"); text(c.specialization,"Специализация");
        nonNegative(c.experienceYears,"Опыт кандидата"); positive(c.salaryExpectation,"Зарплатные ожидания");
    }
    public static void text(String s, String field) {
        if (s == null || s.isBlank()) throw new BadRequestException(field + ": обязательное поле, не должно быть пустым");
    }
    public static void required(Object value, String field) {
        if (value == null) throw new BadRequestException(field + ": обязательное значение");
    }
    private static void nonNegative(Integer n, String field) {
        if (n == null || n < 0) throw new BadRequestException(field + ": требуется целое число не меньше 0");
    }
    private static void positive(BigDecimal n, String field) {
        if (n == null || n.signum() <= 0) throw new BadRequestException(field + ": требуется число больше 0");
    }
    public static VacancyStatus vacancyStatus(String value) {
        required(value,"Статус вакансии");
        try { return VacancyStatus.valueOf(value); }
        catch (IllegalArgumentException e) { throw new BadRequestException("Неизвестный статус вакансии: " + value); }
    }
    public static ApplicationStatus applicationStatus(String value) {
        required(value,"Статус кандидатуры");
        try { return ApplicationStatus.valueOf(value); }
        catch (IllegalArgumentException e) { throw new BadRequestException("Неизвестный статус кандидатуры: " + value); }
    }
}
