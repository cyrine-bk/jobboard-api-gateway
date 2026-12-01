package esprit.canditature.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;

/**
 * Candidature renvoyee par l'API.
 * candidate et job ne sont remplis que pour GET /applications/{id} (appels Feign),
 * ils sont omis dans la liste pour ne pas faire 2 appels distants par ligne.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApplicationResponse(Long id,
                                  Long candidateId,
                                  Long jobId,
                                  String motivation,
                                  LocalDate applicationDate,
                                  Candidate candidate,
                                  JobDto job) {
}
