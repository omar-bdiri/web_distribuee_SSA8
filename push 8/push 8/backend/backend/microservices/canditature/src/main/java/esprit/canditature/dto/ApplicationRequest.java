package esprit.canditature.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Data sent to apply to a job. Without applicationDate, today is used. */
public record ApplicationRequest(
        @NotNull(message = "candidateId est obligatoire") Long candidateId,
        @NotNull(message = "jobId est obligatoire") Long jobId,
        @NotBlank(message = "motivation est obligatoire") @Size(max = 1000) String motivation,
        // Rule 5
        @PastOrPresent(message = "applicationDate ne peut pas être dans le futur") LocalDate applicationDate
) {
}
