package esprit.canditature.dto;

import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Fields that can be changed. A field that is not sent keeps its value. */
public record ApplicationUpdate(
        @Pattern(regexp = "(?s).*\\S.*", message = "motivation ne peut pas être vide") @Size(max = 1000) String motivation,
        @PastOrPresent(message = "applicationDate ne peut pas être dans le futur") LocalDate applicationDate
) {
}
