package domain.hikes

import application.services.EventPublisher
import java.time.Clock
import java.time.Instant
import java.util.UUID

class RandonneeFacade(
    private val repository: RandonneeRepository,
    private val eventPublisher: EventPublisher,
    private val clock: Clock = Clock.systemUTC()
) {
    fun obtenir(id: UUID): Randonnee {
        return requireNotNull(repository.findById(id)) {
            "Randonnée introuvable : $id"
        }
    }

    fun fermer(id: UUID) {
        val randonnee = obtenir(id)

        if (Instant.now(clock).isBefore(randonnee.dateLimite.toInstant())) {
            return
        }

        if (randonnee.statut != StatutRandonnee.OUVERTE &&
            randonnee.statut != StatutRandonnee.COMPLETE
        ) {
            return
        }

        randonnee.fermer()
        repository.save(randonnee)

        eventPublisher.publish(RandonneeFermee(randonnee.id))
        publierChangement(randonnee)
    }

    fun verifierAvantDateLimite(id: UUID) {
        val randonnee = obtenir(id)

        require(
            randonnee.statut == StatutRandonnee.OUVERTE ||
                randonnee.statut == StatutRandonnee.COMPLETE
        ) {
            "La randonnée n'autorise plus cette opération."
        }

        require(
            Instant.now(clock).isBefore(randonnee.dateLimite.toInstant())
        ) {
            "La date limite est atteinte."
        }
    }

    fun marquerOuverte(id: UUID) {
        val randonnee = obtenir(id)

        verifierAvantDateLimite(id)

        if (randonnee.statut == StatutRandonnee.OUVERTE) {
            return
        }

        randonnee.marquerOuverte()
        repository.save(randonnee)
        publierChangement(randonnee)
    }

    fun marquerComplete(id: UUID) {
        val randonnee = obtenir(id)

        if (randonnee.statut == StatutRandonnee.COMPLETE) {
            return
        }

        randonnee.marquerComplete()
        repository.save(randonnee)
        publierChangement(randonnee)
    }

    private fun publierChangement(randonnee: Randonnee) {
        eventPublisher.publish(
            StatutRandonneeChange(
                changement = randonnee.changementsStatut.last(),
                randonneeId = randonnee.id
            )
        )
    }
}