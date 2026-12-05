package domain.hikers

import java.util.UUID

data class ProfilRandonneurModifie(
    val randonneurId: UUID
)

data class AdhesionModifiee(
    val randonneurId: UUID,
    val ancienStatut: StatutAdhesion,
    val nouveauStatut: StatutAdhesion
)

data class CertificationAjoutee(
    val randonneurId: UUID,
    val certificationId: UUID
)
