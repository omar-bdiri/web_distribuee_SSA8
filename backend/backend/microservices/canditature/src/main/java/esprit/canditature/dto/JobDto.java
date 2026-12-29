package esprit.canditature.dto;

import java.time.LocalDate;

/**
 * Job returned by job. The names are exactly the keys of its JSON; the category is not needed here.
 * available is null when job could not be reached (see JobClientFallbackFactory).
 */
public record JobDto(Long id, String name, String description, Boolean available, LocalDate date) {
}
