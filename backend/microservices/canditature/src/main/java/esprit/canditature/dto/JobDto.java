package esprit.canditature.dto;

import java.time.LocalDate;

/**
 * Offre telle que renvoyee par le microservice job (GET /api/jobs/{id}).
 * Le champ "category" du JSON n'est pas repris : Jackson ignore les cles inconnues.
 */
public record JobDto(Long id,
                     String name,
                     String description,
                     Boolean available,
                     LocalDate date) {
}
