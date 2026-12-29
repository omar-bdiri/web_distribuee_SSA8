package esprit.canditature.dto;

/** Candidate returned by candidat. The names are exactly the keys of its JSON. */
public record Candidate(Long id, String firstname, String lastname, String email, Address address) {
}
