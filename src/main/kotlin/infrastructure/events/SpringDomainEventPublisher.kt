package infrastructure.events

import application.services.EventPublisher
import domain.hikes.*
import domain.hikers.*
import domain.notifications.*
import domain.registrations.*
import domain.trails.SentierActualise
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

@Component
class SpringDomainEventPublisher(
    private val publisher: ApplicationEventPublisher
) : EventPublisher {

    override fun publish(event: RandonneeFermee) =
        publisher.publishEvent(event)

    override fun publish(event: StatutRandonneeChange) =
        publisher.publishEvent(event)

    override fun publish(event: RandonneurCree) =
        publisher.publishEvent(event)

    override fun publish(event: CodeInvitationUtilise) =
        publisher.publishEvent(event)

    override fun publish(event: InscriptionConfirmee) =
        publisher.publishEvent(event)

    override fun publish(event: InscriptionAjouteeAttente) =
        publisher.publishEvent(event)

    override fun publish(event: InscriptionAnnulee) =
        publisher.publishEvent(event)

    override fun publish(event: PositionAttenteModifiee) =
        publisher.publishEvent(event)

    override fun publish(event: NotificationCreee) =
        publisher.publishEvent(event)

    override fun publish(event: NotificationEnvoyee) =
        publisher.publishEvent(event)

    override fun publish(event: EnvoiEchoue) =
        publisher.publishEvent(event)

    override fun publish(event: ProfilRandonneurModifie) =
        publisher.publishEvent(event)

    override fun publish(event: AdhesionModifiee) =
        publisher.publishEvent(event)

    override fun publish(event: CertificationAjoutee) =
        publisher.publishEvent(event)

    override fun publish(event: RandonneeCreee) =
        publisher.publishEvent(event)

    override fun publish(event: SentierActualise) =
        publisher.publishEvent(event)

    override fun publish(event: RandonneeAnnulee) =
        publisher.publishEvent(event)
}
