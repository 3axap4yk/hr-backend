package hr.backend.service.candidate;

import hr.backend.domain.Actor;
import hr.backend.domain.Candidate;
import hr.backend.domain.Role;
import hr.backend.domain.validation.DomainValidator;
import hr.backend.repository.candidate.CandidateRepository;

import java.util.List;

public class CandidateService {
    private final CandidateRepository repository = new CandidateRepository();

    public List<Candidate> getAllCandidates(Actor actor) {
        actor.requireRole(Role.RECRUITER);
        return repository.findAll();
    }

    public Candidate createCandidate(Actor actor, Candidate candidate) {
        actor.requireRole(Role.RECRUITER);
        DomainValidator.candidate(candidate);
        repository.save(candidate);
        return candidate;
    }
}