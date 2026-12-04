package domain.hikes

import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

class Randonnee(
    val id: UUID,
    val titre: String,
    val description: String,
    val sentierId: UUID,
    val organisateurId: UUID,
    val dateDebut: ZonedDateTime,
    val duree: Int,
    val capacite: Int,
    val dateLimite: ZonedDateTime,
    statutInitial: StatutRandonnee = StatutRandonnee.OUVERTE,
    private val clock: Clock = Clock.systemUTC()
) {
    var statut: StatutRandonnee = statutInitial
        private set

    private val historique = mutableListOf<ChangementStatut>()

    val changementsStatut: List<ChangementStatut>
        get() = historique.toList()

    fun fermer() {
        if (statut != StatutRandonnee.OUVERTE &&
            statut != StatutRandonnee.COMPLETE
        ) {
            return
        }

        val ancienStatut = statut
        statut = StatutRandonnee.FERMEE

        historique.add(
            ChangementStatut(
                id = UUID.randomUUID(),
                ancienStatut = ancienStatut,
                nouveauStatut = statut,
                dateHeure = ZonedDateTime.now(clock),
                auteurId = null,
                motif = null
            )
        )
    }
}