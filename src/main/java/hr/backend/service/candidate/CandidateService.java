package hr.backend.service.candidate;

import hr.backend.domain.Candidate;
import hr.backend.repository.candidate.CandidateRepository;

import java.util.List;

public class CandidateService {
    private final CandidateRepository repository = new CandidateRepository();

    public List<Candidate> getAllCandidates() {
        // TODO (B): Добавить проверки прав
        return repository.findAll();
    }

    public void createCandidate(Candidate candidate) {
        // TODO (B): Валидация полей
        // repository.save(candidate);
        throw new UnsupportedOperationException("Бизнес-логика создания еще не реализована");
    }
}