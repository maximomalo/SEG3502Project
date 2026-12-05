package application.services

import domain.hikes.*
import domain.hikers.*
import domain.registrations.*
import domain.notifications.*

interface EventPublisher {
    fun publish(event: RandonneeFermee)
    fun publish(event: StatutRandonneeChange)
    fun publish(event: RandonneurCree)
    fun publish(event: CodeInvitationUtilise)
    fun publish(event: InscriptionConfirmee)
    fun publish(event: InscriptionAjouteeAttente)
    fun publish(event: InscriptionAnnulee)
    fun publish(event: PositionAttenteModifiee)
    fun publish(event: NotificationCreee)
    fun publish(event: NotificationEnvoyee)
    fun publish(event: EnvoiEchoue)

    fun publish(event: ProfilRandonneurModifie)
    fun publish(event: AdhesionModifiee)
    fun publish(event: CertificationAjoutee)

    fun publish(event: RandonneeCreee)

    fun publish(event: domain.trails.SentierActualise)

    fun publish(event: RandonneeAnnulee)
}
