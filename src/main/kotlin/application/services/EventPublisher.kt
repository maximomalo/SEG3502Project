package application.services

import domain.hikes.RandonneeFermee
import domain.hikes.StatutRandonneeChange
import domain.hikers.RandonneurCree
import domain.hikers.CodeInvitationUtilise

interface EventPublisher {
    fun publish(event: RandonneeFermee)

    fun publish(event: StatutRandonneeChange)

    fun publish(event: RandonneurCree)

    fun publish(event: CodeInvitationUtilise)
}
