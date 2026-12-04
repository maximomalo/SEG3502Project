package domain.hikers

import java.time.LocalDate
import java.util.UUID

data class Certification(
    val id: UUID,
    val numero: String,
    val dateDelivrance: LocalDate,
    val dateExpiration: LocalDate,
    val niveauOrganisateur: NiveauHabilete
) {
    init {
        require(numero.isNotBlank()) {
            "Le numéro de certification est obligatoire."
        }
        require(!dateExpiration.isBefore(dateDelivrance)) {
            "L'expiration ne peut pas précéder la délivrance."
        }
    }

    fun valideAu(date: LocalDate): Boolean {
        return !date.isBefore(dateDelivrance) &&
            !date.isAfter(dateExpiration)
    }
}
