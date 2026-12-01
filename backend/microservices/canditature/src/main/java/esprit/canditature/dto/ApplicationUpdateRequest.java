package esprit.canditature.dto;

import java.time.LocalDate;

/** Corps du PUT : on ne peut modifier que la motivation et/ou la date. */
public record ApplicationUpdateRequest(String motivation,
                                       LocalDate applicationDate) {
}
