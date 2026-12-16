package hr.backend.domain.matching;

/** Оценка кандидата в формате, описанном в контракте API. */
public record MatchResult(Long candidateId, String name, int totalScore, Criteria criteria) {
    public record Criteria(Criterion specialization, Criterion experience, Criterion salary) {}

    public record Criterion(int score, String explanation) {}
}
