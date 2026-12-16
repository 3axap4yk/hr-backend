package hr.backend.domain.validation;
import hr.backend.domain.*;
import hr.backend.domain.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
class DomainValidatorTest {
    private Vacancy vacancy() {
        Vacancy v=new Vacancy(); v.companyId="C1";v.title="Developer";v.specialization="Java";
        v.minExperienceYears=0;v.salaryBudgetMax=new BigDecimal("0.01");return v;
    }
    private Candidate candidate() {
        Candidate c=new Candidate();c.name="Name";c.specialization="Java";c.experienceYears=0;
        c.salaryExpectation=new BigDecimal("0.01");return c;
    }
    @Test void validBoundariesAndMissingObjects() {
        assertDoesNotThrow(() -> DomainValidator.vacancy(vacancy()));
        assertDoesNotThrow(() -> DomainValidator.candidate(candidate()));
        assertThrows(BadRequestException.class, () -> DomainValidator.vacancy(null));
        assertThrows(BadRequestException.class, () -> DomainValidator.candidate(null));
    }
    @Test void allRequiredTextFields() {
        for (String text : new String[]{null,""," \t\n"}) {
            Vacancy title=vacancy();title.title=text;
            assertThrows(BadRequestException.class, () -> DomainValidator.vacancy(title));
            Vacancy spec=vacancy();spec.specialization=text;
            assertThrows(BadRequestException.class, () -> DomainValidator.vacancy(spec));
            Vacancy company=vacancy();company.companyId=text;
            assertThrows(BadRequestException.class, () -> DomainValidator.vacancy(company));
            Candidate name=candidate();name.name=text;
            assertThrows(BadRequestException.class, () -> DomainValidator.candidate(name));
            Candidate candidateSpec=candidate();candidateSpec.specialization=text;
            assertThrows(BadRequestException.class, () -> DomainValidator.candidate(candidateSpec));
        }
    }
    @Test void missingAndNegativeExperience() {
        for (Integer exp : new Integer[]{null,-1}) {
            Vacancy v=vacancy();v.minExperienceYears=exp;
            assertThrows(BadRequestException.class, () -> DomainValidator.vacancy(v));
            Candidate c=candidate();c.experienceYears=exp;
            assertThrows(BadRequestException.class, () -> DomainValidator.candidate(c));
        }
    }
    @Test void missingZeroAndNegativeSalary() {
        for (BigDecimal salary : new BigDecimal[]{null,BigDecimal.ZERO,new BigDecimal("-0.01")}) {
            Vacancy v=vacancy();v.salaryBudgetMax=salary;
            assertThrows(BadRequestException.class, () -> DomainValidator.vacancy(v));
            Candidate c=candidate();c.salaryExpectation=salary;
            assertThrows(BadRequestException.class, () -> DomainValidator.candidate(c));
        }
    }
    @Test void exactDatabaseEnumValues() {
        for (VacancyStatus s : VacancyStatus.values()) assertEquals(s,DomainValidator.vacancyStatus(s.name()));
        for (ApplicationStatus s : ApplicationStatus.values()) assertEquals(s,DomainValidator.applicationStatus(s.name()));
        for (String s : new String[]{null,"","OPEN","unknown"})
            assertThrows(BadRequestException.class, () -> DomainValidator.vacancyStatus(s));
        for (String s : new String[]{null,"","PROPOSED","unknown"})
            assertThrows(BadRequestException.class, () -> DomainValidator.applicationStatus(s));
    }
    @Test void validationMessagesAreInRussian() {
        assertEquals("Вакансия: обязательное значение", assertThrows(BadRequestException.class,
                () -> DomainValidator.vacancy(null)).getMessage());
        assertEquals("Кандидат: обязательное значение", assertThrows(BadRequestException.class,
                () -> DomainValidator.candidate(null)).getMessage());
        Candidate c = candidate(); c.name = " ";
        assertEquals("Имя кандидата: обязательное поле, не должно быть пустым", assertThrows(BadRequestException.class,
                () -> DomainValidator.candidate(c)).getMessage());
        c.name = "Иван"; c.experienceYears = -1;
        assertEquals("Опыт кандидата: требуется целое число не меньше 0", assertThrows(BadRequestException.class,
                () -> DomainValidator.candidate(c)).getMessage());
        c.experienceYears = 0; c.salaryExpectation = BigDecimal.ZERO;
        assertEquals("Зарплатные ожидания: требуется число больше 0", assertThrows(BadRequestException.class,
                () -> DomainValidator.candidate(c)).getMessage());
        assertEquals("Неизвестный статус вакансии: OPEN", assertThrows(BadRequestException.class,
                () -> DomainValidator.vacancyStatus("OPEN")).getMessage());
        assertEquals("Неизвестный статус кандидатуры: UNKNOWN", assertThrows(BadRequestException.class,
                () -> DomainValidator.applicationStatus("UNKNOWN")).getMessage());
    }}
