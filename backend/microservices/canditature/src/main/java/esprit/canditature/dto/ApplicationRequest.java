package esprit.canditature.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Corps du POST /mic3/candidature/applications */
public record ApplicationRequest(
        @NotNull(message = "candidateId est obligatoire")
        Long candidateId,

        @NotNull(message = "jobId est obligatoire")
        Long jobId,

        @NotBlank(message = "la motivation est obligatoire")
        String motivation,

        // facultative : date du jour si absente
        LocalDate applicationDate
) {
}
