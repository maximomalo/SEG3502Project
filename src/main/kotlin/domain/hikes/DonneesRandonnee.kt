package domain.hikes

import java.time.ZonedDateTime
import java.util.UUID

data class DonneesRandonnee(
    val titre: String,
    val description: String,
    val dateDebut: ZonedDateTime,
    val dateLimite: ZonedDateTime,
    val sentierId: UUID,
    val organisateurId: UUID,
    val capacite: Int,
    val duree: Int
)
