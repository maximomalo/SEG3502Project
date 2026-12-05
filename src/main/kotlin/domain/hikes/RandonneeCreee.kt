package domain.hikes

import java.util.UUID

data class RandonneeCreee(
    val randonneeId: UUID,
    val organisateurId: UUID
)
