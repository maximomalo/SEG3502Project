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
    fun fermer(id: UUID) {
        val randonnee = requireNotNull(repository.findById(id)) {
            "Randonnée introuvable : $id"
        }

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

        val changement = randonnee.changementsStatut.last()

        eventPublisher.publish(RandonneeFermee(randonnee.id))
        eventPublisher.publish(
            StatutRandonneeChange(
                changement = changement,
                randonneeId = randonnee.id
            )
        )
    }
}