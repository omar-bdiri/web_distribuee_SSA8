package esprit.canditature.dto;

/** Address nested in the JSON of candidat. */
public record Address(Long id, String street, String houseNumber, String zipCode, Long candidateId) {
}
