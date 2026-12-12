package infrastructure.factories

import domain.registrations.Inscription
import domain.registrations.InscriptionFactory
import domain.registrations.StatutInscription
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

@Component
class DefaultInscriptionFactory(
    private val clock: Clock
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
