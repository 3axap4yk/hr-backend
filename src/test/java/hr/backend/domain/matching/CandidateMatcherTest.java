package hr.backend.domain.matching;
import hr.backend.domain.*;
import hr.backend.domain.exception.ConflictException;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class CandidateMatcherTest {
    private Vacancy vacancy(String spec, int exp, String budget) {
        Vacancy v = new Vacancy(); v.status = "open"; v.companyId = "C1"; v.title = "Developer"; v.specialization = spec;
        v.minExperienceYears = exp; v.salaryBudgetMax = new BigDecimal(budget); return v;
    }
    private Candidate candidate(long id, String spec, int exp, String salary) {
        Candidate c = new Candidate(); c.candidateId = id; c.name = "Candidate"; c.specialization = spec;
        c.experienceYears = exp; c.salaryExpectation = new BigDecimal(salary); return c;
    }
    @Test void referenceExamplesAndExplanations() {
        var candidates = List.of(candidate(3,"QA",1,"230000"), candidate(2,"Java",1,"190000"),candidate(1,"Java",4,"180000"));
        var v1 = CandidateMatcher.match(vacancy("Java",3,"200000"),candidates);
        assertEquals(List.of(1L,2L,3L),v1.stream().map(MatchResult::candidateId).toList());
        assertEquals(List.of(3,2,0),v1.stream().map(MatchResult::totalScore).toList());
        assertEquals(1,v1.get(1).criteria().specialization().score());
        assertEquals(0,v1.get(1).criteria().experience().score());
        assertEquals(1,v1.get(1).criteria().salary().score());
        assertEquals("Candidate",v1.get(0).name());
        for (var result : v1) {
            assertFalse(result.criteria().specialization().explanation().isBlank());
            assertFalse(result.criteria().experience().explanation().isBlank());
            assertFalse(result.criteria().salary().explanation().isBlank());
        }
        var v2 = CandidateMatcher.match(vacancy("QA",2,"150000"),candidates);
        assertEquals(List.of(1L,3L,2L),v2.stream().map(MatchResult::candidateId).toList());
        assertEquals(List.of(1,1,0),v2.stream().map(MatchResult::totalScore).toList());
        assertEquals(3L,candidates.get(0).candidateId);
    }
    @Test void equalBoundariesCaseAndWhitespace() {
        assertEquals(3,CandidateMatcher.match(vacancy("  jAvA  ",3,"200000.00"),List.of(candidate(1," JAVA ",3,"200000"))).get(0).totalScore());
    }
    @Test void closedVacancyIsRejected() {
        Vacancy v = vacancy("Java",0,"1"); v.status = "closed";
        assertThrows(ConflictException.class, () -> CandidateMatcher.match(v,List.of()));
    }
    @Test void emptyCandidates() { assertTrue(CandidateMatcher.match(vacancy("Java",0,"1"),List.of()).isEmpty()); }
    @Test void resultMatchesApiJsonContract() throws Exception {
        var result = CandidateMatcher.match(vacancy("Java",3,"200000"),
                List.of(candidate(1,"Java",4,"180000"))).get(0);
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var json = mapper.readTree(mapper.writeValueAsBytes(result));
        assertEquals(4,json.size());
        assertEquals(1,json.get("candidateId").asLong());
        assertEquals("Candidate",json.get("name").asText());
        assertEquals(3,json.get("totalScore").asInt());
        assertEquals(3,json.get("criteria").size());
        for (String criterion : List.of("specialization","experience","salary")) {
            var detail = json.get("criteria").get(criterion);
            assertEquals(2,detail.size());
            assertEquals(1,detail.get("score").asInt());
            assertFalse(detail.get("explanation").asText().isBlank());
        }
    }
    @Test void explanationsContainActualValuesForBothOutcomes() {
        var results = CandidateMatcher.match(vacancy("Java", 3, "200000"),
                List.of(candidate(1,"Java",4,"180000"), candidate(2,"QA",1,"230000")));
        assertEquals("Специализация совпадает: Java и Java", results.get(0).criteria().specialization().explanation());
        assertEquals("Опыт 4 года, требуется 3 года", results.get(0).criteria().experience().explanation());
        assertEquals("Ожидания 180000 не превышают бюджет 200000", results.get(0).criteria().salary().explanation());
        assertEquals("Специализации различаются: QA и Java", results.get(1).criteria().specialization().explanation());
        assertEquals("Опыт 1 год, требуется 3 года", results.get(1).criteria().experience().explanation());
        assertEquals("Ожидания 230000 превышают бюджет 200000", results.get(1).criteria().salary().explanation());
    }

    @Test void experienceUsesCorrectUnitsAndSalaryPreservesDecimals() {
        for (var entry : Map.of(0,"0 лет",1,"1 год",2,"2 года",5,"5 лет",11,"11 лет",14,"14 лет",21,"21 год",22,"22 года",25,"25 лет",111,"111 лет").entrySet()) {
            var criteria = CandidateMatcher.match(vacancy("Java",entry.getKey(),"200000.50"),
                    List.of(candidate(1,"Java",entry.getKey(),"200000.50"))).get(0).criteria();
            assertEquals("Опыт " + entry.getValue() + ", требуется " + entry.getValue(), criteria.experience().explanation());
            assertEquals(1, criteria.experience().score());
            assertEquals("Ожидания 200000.50 не превышают бюджет 200000.50", criteria.salary().explanation());
            assertEquals(1, criteria.salary().score());
        }
    }}
