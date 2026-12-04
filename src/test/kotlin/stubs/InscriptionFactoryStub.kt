package stubs

import domain.registrations.Inscription
import domain.registrations.InscriptionFactory
import domain.registrations.StatutInscription
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

class InscriptionFactoryStub(
    private val clock: Clock = Clock.systemUTC()
) : InscriptionFactory {

    override fun create(
        randonneeId: UUID,
        randonneurId: UUID
    ): Inscription {
        return Inscription(
            id = UUID.randomUUID(),
            randonneeId = randonneeId,
            randonneurId = randonneurId,
            dateDemande = ZonedDateTime.now(clock),
            statutInitial = StatutInscription.CONFIRMEE,
            clock = clock
        )
    }
}
