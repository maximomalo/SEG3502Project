package domain.hikes

data class StatutRandonneeChange(
    val changement: ChangementStatut,
    val randonneeId: java.util.UUID
)