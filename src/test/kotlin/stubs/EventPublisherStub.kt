package stubs

import application.services.EventPublisher
import domain.hikes.*
import domain.hikers.*
import domain.registrations.*
import domain.notifications.*

class EventPublisherStub : EventPublisher {
    val randonneesFermees = mutableListOf<RandonneeFermee>()
    val changementsStatut = mutableListOf<StatutRandonneeChange>()
    val randonneursCrees = mutableListOf<RandonneurCree>()
    val invitationsUtilisees = mutableListOf<CodeInvitationUtilise>()
    val inscriptionsConfirmees = mutableListOf<InscriptionConfirmee>()
    val inscriptionsEnAttente = mutableListOf<InscriptionAjouteeAttente>()
    val inscriptionsAnnulees = mutableListOf<InscriptionAnnulee>()
    val positionsModifiees = mutableListOf<PositionAttenteModifiee>()
    val notificationsCreees = mutableListOf<NotificationCreee>()
    val notificationsEnvoyees = mutableListOf<NotificationEnvoyee>()
    val envoisEchoues = mutableListOf<EnvoiEchoue>()

    override fun publish(event: RandonneeFermee) {
        randonneesFermees.add(event)
    }

    override fun publish(event: StatutRandonneeChange) {
        changementsStatut.add(event)
    }

    override fun publish(event: RandonneurCree) {
        randonneursCrees.add(event)
    }

    override fun publish(event: CodeInvitationUtilise) {
        invitationsUtilisees.add(event)
    }

    override fun publish(event: InscriptionConfirmee) {
        inscriptionsConfirmees.add(event)
    }

    override fun publish(event: InscriptionAjouteeAttente) {
        inscriptionsEnAttente.add(event)
    }

    override fun publish(event: InscriptionAnnulee) {
        inscriptionsAnnulees.add(event)
    }

    override fun publish(event: PositionAttenteModifiee) {
        positionsModifiees.add(event)
    }

    override fun publish(event: NotificationCreee) {
        notificationsCreees.add(event)
    }

    override fun publish(event: NotificationEnvoyee) {
        notificationsEnvoyees.add(event)
    }

    override fun publish(event: EnvoiEchoue) {
        envoisEchoues.add(event)
    }

    val profilsModifies = mutableListOf<ProfilRandonneurModifie>()
    val adhesionsModifiees = mutableListOf<AdhesionModifiee>()
    val certificationsAjoutees = mutableListOf<CertificationAjoutee>()

    override fun publish(event: ProfilRandonneurModifie) {
        profilsModifies.add(event)
    }

    override fun publish(event: AdhesionModifiee) {
        adhesionsModifiees.add(event)
    }

    override fun publish(event: CertificationAjoutee) {
        certificationsAjoutees.add(event)
    }

    val randonneesCreees = mutableListOf<RandonneeCreee>()

    override fun publish(event: RandonneeCreee) {
        randonneesCreees.add(event)
    }

    val sentiersActualises = mutableListOf<domain.trails.SentierActualise>()

    override fun publish(event: domain.trails.SentierActualise) {
        sentiersActualises.add(event)
    }

    val randonneesAnnulees = mutableListOf<RandonneeAnnulee>()

    override fun publish(event: RandonneeAnnulee) {
        randonneesAnnulees.add(event)
    }
}
