package domain.hikes

import java.time.ZonedDateTime
import java.util.UUID

data class ChangementStatut(
    val id: UUID,
    val ancienStatut: StatutRandonnee?,
    val nouveauStatut: StatutRandonnee,
    val dateHeure: ZonedDateTime,
    val auteurId: UUID?,
    val motif: String?
)