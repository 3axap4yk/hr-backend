package hr.backend.service.matching;

import hr.backend.domain.Actor;
import hr.backend.domain.Role;
import hr.backend.domain.Vacancy;
import hr.backend.domain.exception.NotFoundException;
import hr.backend.domain.matching.CandidateMatcher;
import hr.backend.repository.candidate.CandidateRepository;
import hr.backend.repository.vacancy.VacancyRepository;

import java.util.LinkedHashMap;
import java.util.Map;

public class MatchingService {

    private final VacancyRepository vacancyRepository;
    private final CandidateRepository candidateRepository;

    public MatchingService() {
        this(new VacancyRepository(), new CandidateRepository());
    }

    MatchingService(VacancyRepository vacancyRepository, CandidateRepository candidateRepository) {
        this.vacancyRepository = vacancyRepository;
        this.candidateRepository = candidateRepository;
    }

    /** Подбор кандидатов под вакансию: только рекрутер. */
    public Map<String, Object> match(Actor actor, long vacancyId) {
        actor.requireRole(Role.RECRUITER);
        Vacancy vacancy = vacancyRepository.findById(vacancyId);
        if (vacancy == null) {
            throw new NotFoundException("Вакансия не найдена: " + vacancyId);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("vacancyId", vacancyId);
        result.put("matches", CandidateMatcher.match(vacancy, candidateRepository.findAll()));
        return result;
    }
}