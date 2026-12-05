package domain.hikes

import java.util.UUID

data class RandonneeAnnulee(
    val randonneeId: UUID,
    val auteurId: UUID,
    val motif: String
)
