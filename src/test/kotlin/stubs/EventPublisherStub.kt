package stubs

import application.services.EventPublisher
import domain.hikes.RandonneeFermee
import domain.hikes.StatutRandonneeChange
import domain.hikers.RandonneurCree
import domain.hikers.CodeInvitationUtilise

class EventPublisherStub : EventPublisher {
    val randonneesFermees = mutableListOf<RandonneeFermee>()
    val changementsStatut = mutableListOf<StatutRandonneeChange>()
    val randonneursCrees = mutableListOf<RandonneurCree>()
    val invitationsUtilisees = mutableListOf<CodeInvitationUtilise>()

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
}
