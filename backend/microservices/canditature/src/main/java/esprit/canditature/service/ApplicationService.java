package esprit.canditature.service;

import esprit.canditature.dto.ApplicationRequest;
import esprit.canditature.dto.ApplicationResponse;
import esprit.canditature.dto.ApplicationUpdateRequest;
import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.JobDto;
import esprit.canditature.entity.Application;
import esprit.canditature.exception.BadRequestException;
import esprit.canditature.exception.ConflictException;
import esprit.canditature.exception.ResourceNotFoundException;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.feignClient.JobClient;
import esprit.canditature.repository.ApplicationRepository;
import feign.FeignException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ApplicationService implements IApplicationService {

    private final ApplicationRepository applicationRepository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public ApplicationService(ApplicationRepository applicationRepository,
                              CandidatClient candidatClient,
                              JobClient jobClient) {
        this.applicationRepository = applicationRepository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll(Long candidateId, Long jobId) {
        List<Application> applications;
        if (candidateId != null && jobId != null) {
            applications = applicationRepository.findByCandidateIdAndJobId(candidateId, jobId);
        } else if (candidateId != null) {
            applications = applicationRepository.findByCandidateId(candidateId);
        } else if (jobId != null) {
            applications = applicationRepository.findByJobId(jobId);
        } else {
            applications = applicationRepository.findAll();
        }
        // pas d'appel Feign ici : on renvoie seulement les identifiants
        return applications.stream()
                .map(a -> toResponse(a, null, null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponse findById(Long id) {
        Application application = getApplication(id);
        // candidature enrichie : 2 appels Feign (candidat + job)
        Candidate candidate = fetchCandidate(application.getCandidateId());
        JobDto job = fetchJob(application.getJobId());
        return toResponse(application, candidate, job);
    }

    @Override
    @Transactional
    public ApplicationResponse create(ApplicationRequest request) {
        // regles locales d'abord : pas besoin d'appeler les autres services si elles echouent
        LocalDate date = request.applicationDate() != null ? request.applicationDate() : LocalDate.now();
        checkDateNotInFuture(date);                                                   // regle 5

        if (applicationRepository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw new ConflictException("Le candidat " + request.candidateId()
                    + " a deja postule au job " + request.jobId());                    // regle 4
        }

        Candidate candidate = fetchCandidate(request.candidateId());                 // regle 1
        JobDto job = fetchJob(request.jobId());                                       // regle 2

        if (!Boolean.TRUE.equals(job.available())) {
            throw new ConflictException("Le job " + job.id() + " n'est plus disponible"); // regle 3
        }

        Application saved = applicationRepository.save(
                new Application(request.candidateId(), request.jobId(), request.motivation().trim(), date));
        return toResponse(saved, candidate, job);
    }

    @Override
    @Transactional
    public ApplicationResponse update(Long id, ApplicationUpdateRequest request) {
        Application application = getApplication(id);

        if (request.motivation() != null) {
            if (request.motivation().isBlank()) {
                throw new BadRequestException("La motivation ne peut pas etre vide");
            }
            application.setMotivation(request.motivation().trim());
        }
        if (request.applicationDate() != null) {
            checkDateNotInFuture(request.applicationDate());
            application.setApplicationDate(request.applicationDate());
        }
        return toResponse(applicationRepository.save(application), null, null);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Application application = getApplication(id);
        applicationRepository.delete(application);
    }

    // ---------- methodes utilitaires ----------

    private Application getApplication(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature " + id + " introuvable"));
    }

    private void checkDateNotInFuture(LocalDate date) {
        if (date.isAfter(LocalDate.now())) {
            throw new BadRequestException("La date de candidature ne peut pas etre dans le futur");
        }
    }

    // un 404 renvoye par candidat devient un message clair ; les autres erreurs Feign
    // (service arrete, reponse illisible...) remontent au GlobalExceptionHandler (503 / 502)
    private Candidate fetchCandidate(Long candidateId) {
        try {
            return candidatClient.findById(candidateId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Candidat " + candidateId + " introuvable");
        }
    }

    private JobDto fetchJob(Long jobId) {
        try {
            return jobClient.findById(jobId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Job " + jobId + " introuvable");
        }
    }

    private ApplicationResponse toResponse(Application a, Candidate candidate, JobDto job) {
        return new ApplicationResponse(a.getId(), a.getCandidateId(), a.getJobId(),
                a.getMotivation(), a.getApplicationDate(), candidate, job);
    }
}
