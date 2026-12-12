package domain.hikes

import domain.trails.Difficulte
import java.time.ZonedDateTime
import java.util.UUID

data class FicheRandonnee(
    val id: UUID,
    val titre: String,
    val description: String,
    val dateDebut: ZonedDateTime,
    val dateLimite: ZonedDateTime,
    val duree: Int,
    val capacite: Int,
    val statut: StatutRandonnee,
    val sentierId: UUID,
    val nomSentier: String,
    val difficulte: Difficulte,
    val organisateurId: UUID,
    val nomOrganisateur: String?,
    val placesDisponibles: Int,
    val pointDepart: domain.trails.PointDepart? = null
)
