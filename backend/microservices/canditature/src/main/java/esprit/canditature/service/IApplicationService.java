package esprit.canditature.service;

import esprit.canditature.dto.ApplicationRequest;
import esprit.canditature.dto.ApplicationResponse;
import esprit.canditature.dto.ApplicationUpdateRequest;

import java.util.List;

public interface IApplicationService {

    List<ApplicationResponse> findAll(Long candidateId, Long jobId);

    ApplicationResponse findById(Long id);

    ApplicationResponse create(ApplicationRequest request);

    ApplicationResponse update(Long id, ApplicationUpdateRequest request);

    void delete(Long id);
}
