package esprit.canditature.dto;

/**
 * Candidat tel que renvoye par le microservice candidat (GET /mic1/candidates/{id}).
 * Les noms des champs reprennent exactement les cles du JSON.
 */
public record Candidate(Long id,
                        String firstname,
                        String lastname,
                        String email,
                        Address address) {
}
