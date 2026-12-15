package hr.backend.service.candidate;

import hr.backend.domain.Actor;
import hr.backend.domain.Candidate;
import hr.backend.domain.Role;
import hr.backend.domain.Vacancy;
import hr.backend.domain.exception.ForbiddenException;
import hr.backend.domain.exception.NotFoundException;
import hr.backend.repository.application.ApplicationRepository;
import hr.backend.repository.vacancy.VacancyRepository;
import hr.backend.domain.validation.DomainValidator;
import hr.backend.repository.candidate.CandidateRepository;

import java.util.List;

public class CandidateService {
    private final CandidateRepository repository;
    private final VacancyRepository vacancyRepository;
    private final ApplicationRepository applicationRepository;

    public CandidateService() {
        this(new CandidateRepository(), new VacancyRepository(), new ApplicationRepository());
    }

    CandidateService(CandidateRepository repository, VacancyRepository vacancyRepository,
            ApplicationRepository applicationRepository) {
        this.repository = repository;
        this.vacancyRepository = vacancyRepository;
        this.applicationRepository = applicationRepository;
    }

    public Candidate getCandidate(Actor actor, long candidateId) {
        if (actor == null || (!actor.isRecruiter() && !actor.isCompany())) {
            throw new ForbiddenException("Не указана допустимая роль участника");
        }
        Candidate candidate = repository.findById(candidateId);
        if (candidate == null) {
            throw new NotFoundException("Кандидат не найден: " + candidateId);
        }
        if (actor.isRecruiter()) {
            return candidate;
        }
        if (actor.companyId() != null && !actor.companyId().isBlank()) {
            for (Vacancy vacancy : vacancyRepository.findAll()) {
                if (actor.companyId().equals(vacancy.companyId)
                        && applicationRepository.existsByVacancyAndCandidate(vacancy.vacancyId, candidateId)) {
                    return candidate;
                }
            }
        }
        throw new ForbiddenException("Кандидат не предложен на вакансии вашей компании");
    }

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