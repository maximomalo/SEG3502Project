package domain.registrations

import java.util.UUID

data class InscriptionConfirmee(
    val inscriptionId: UUID,
    val randonneeId: UUID,
    val randonneurId: UUID
)

data class InscriptionAjouteeAttente(
    val inscriptionId: UUID,
    val randonneeId: UUID,
    val randonneurId: UUID,
    val position: Int
)

data class InscriptionAnnulee(
    val inscriptionId: UUID,
    val randonneeId: UUID,
    val randonneurId: UUID
)

data class PositionAttenteModifiee(
    val inscriptionId: UUID,
    val anciennePosition: Int,
    val nouvellePosition: Int
)
