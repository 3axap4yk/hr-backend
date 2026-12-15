package hr.backend.service.candidate;

import hr.backend.domain.Actor;
import hr.backend.domain.Candidate;
import hr.backend.domain.Role;
import hr.backend.domain.validation.DomainValidator;
import hr.backend.repository.candidate.CandidateRepository;

import java.util.List;

public class CandidateService {
    private final CandidateRepository repository = new CandidateRepository();

    /** Список кандидатов — только recruiter. */
    public List<Candidate> getAllCandidates(Actor actor) {
        actor.requireRole(Role.RECRUITER);
        return repository.findAll();
    }

    /** Создать кандидата — только recruiter, поля валидируются. */
    public Candidate createCandidate(Candidate candidate, Actor actor) {
        actor.requireRole(Role.RECRUITER);
        DomainValidator.candidate(candidate);
        repository.save(candidate);
        return candidate;
    }
}