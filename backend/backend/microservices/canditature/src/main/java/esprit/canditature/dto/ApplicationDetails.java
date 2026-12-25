package esprit.canditature.dto;

import java.time.LocalDate;

/** Application stored here + candidate read in CANDIDAT + job read in JOB. */
public record ApplicationDetails(Long id, String motivation, LocalDate applicationDate, Candidate candidate, JobDto job) {
}
