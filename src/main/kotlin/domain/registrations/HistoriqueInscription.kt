package domain.registrations

import java.time.ZonedDateTime
import java.util.UUID

data class HistoriqueInscription(
    val id: UUID,
    val statutAvant: StatutInscription,
    val statutApres: StatutInscription,
    val dateHeure: ZonedDateTime
)
