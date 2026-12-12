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
    private val clock: Clock = Clock.systemUTC(),
    historiqueInitial: List<ChangementStatut> = emptyList()
) {
    var statut: StatutRandonnee = statutInitial
        private set

    private val historique = historiqueInitial.toMutableList()

    val changementsStatut: List<ChangementStatut>
        get() = historique.toList()

    fun enregistrerCreation() {
        check(statut == StatutRandonnee.OUVERTE) {
            "Une nouvelle randonnée doit être ouverte."
        }

        check(historique.isEmpty()) {
            "La création a déjà été enregistrée ou le statut a changé."
        }

        historique.add(
            ChangementStatut(
                id = UUID.randomUUID(),
                ancienStatut = null,
                nouveauStatut = statut,
                dateHeure = ZonedDateTime.now(clock),
                auteurId = organisateurId,
                motif = null
            )
        )
    }

    fun annuler(motif: String, auteurId: UUID) {
        require(motif.isNotBlank()) {
            "Le motif d'annulation est obligatoire."
        }

        require(statut != StatutRandonnee.ANNULEE) {
            "La randonnée est déjà annulée."
        }

        require(
            ZonedDateTime.now(clock).isBefore(dateDebut)
        ) {
            "La randonnée a déjà commencé."
        }

        val ancienStatut = statut
        statut = StatutRandonnee.ANNULEE

        historique.add(
            ChangementStatut(
                id = UUID.randomUUID(),
                ancienStatut = ancienStatut,
                nouveauStatut = statut,
                dateHeure = ZonedDateTime.now(clock),
                auteurId = auteurId,
                motif = motif
            )
        )
    }

    fun fermer() {
        if (statut != StatutRandonnee.OUVERTE &&
            statut != StatutRandonnee.COMPLETE
        ) {
            return
        }

        changerStatut(StatutRandonnee.FERMEE)
    }

    fun marquerComplete() {
        check(statut == StatutRandonnee.OUVERTE) {
            "Seule une randonnée ouverte peut devenir complète."
        }

        changerStatut(StatutRandonnee.COMPLETE)
    }

    fun marquerOuverte() {
        check(statut == StatutRandonnee.COMPLETE) {
            "Seule une randonnée complète peut être rouverte."
        }

        changerStatut(StatutRandonnee.OUVERTE)
    }

    private fun changerStatut(nouveauStatut: StatutRandonnee) {
        val ancienStatut = statut
        statut = nouveauStatut

        historique.add(
            ChangementStatut(
                id = UUID.randomUUID(),
                ancienStatut = ancienStatut,
                nouveauStatut = nouveauStatut,
                dateHeure = ZonedDateTime.now(clock),
                auteurId = null,
                motif = null
            )
        )
    }
}