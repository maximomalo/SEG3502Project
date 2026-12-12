package domain.registrations

import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

class Inscription(
    val id: UUID,
    val randonneeId: UUID,
    val randonneurId: UUID,
    val dateDemande: ZonedDateTime,
    statutInitial: StatutInscription,
    positionInitiale: Int? = null,
    private val clock: Clock = Clock.systemUTC(),
    historiqueInitial: List<HistoriqueInscription> = emptyList()
) {
    var statut: StatutInscription = statutInitial
        private set

    var positionAttente: Int? = positionInitiale
        private set

    private val historique = historiqueInitial.toMutableList()

    val changementsStatut: List<HistoriqueInscription>
        get() = historique.toList()

    init {
        require(
            if (statutInitial == StatutInscription.EN_ATTENTE) {
                positionInitiale != null && positionInitiale > 0
            } else {
                positionInitiale == null
            }
        ) {
            "Une position positive est requise uniquement pour une inscription en attente."
        }
    }

    fun confirmer() {
        check(statut != StatutInscription.ANNULEE) {
            "Une inscription annulée ne peut pas être confirmée."
        }

        changerStatut(StatutInscription.CONFIRMEE)
        positionAttente = null
    }

    fun mettreEnAttente(position: Int) {
        require(position > 0) {
            "La position doit être positive."
        }

        check(statut != StatutInscription.ANNULEE) {
            "Une inscription annulée ne peut pas être remise en attente."
        }

        changerStatut(StatutInscription.EN_ATTENTE)
        positionAttente = position
    }

    fun annuler() {
        changerStatut(StatutInscription.ANNULEE)
        positionAttente = null
    }

    private fun changerStatut(nouveauStatut: StatutInscription) {
        if (statut == nouveauStatut) {
            return
        }

        historique.add(
            HistoriqueInscription(
                id = UUID.randomUUID(),
                statutAvant = statut,
                statutApres = nouveauStatut,
                dateHeure = ZonedDateTime.now(clock)
            )
        )

        statut = nouveauStatut
    }
}
