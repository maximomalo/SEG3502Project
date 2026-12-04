package domain.hikers

import application.services.EventPublisher
import domain.authentication.AuthFacade
import java.util.UUID

class RandonneurFacade(
    private val repository: RandonneurRepository,
    private val invitations: InvitationRepository,
    private val factory: RandonneurFactory,
    private val authFacade: AuthFacade,
    private val eventPublisher: EventPublisher
) {
    fun enregistrer(
        donnees: InscriptionCompte,
        motDePasse: String
    ): UUID {
        val invitation = requireNotNull(
            invitations.findByCode(donnees.codeInvitation)
        ) {
            "Code d'invitation invalide."
        }

        require(!invitation.utilise) {
            "Code d'invitation déjà utilisé."
        }

        require(repository.findByCourriel(donnees.courriel) == null) {
            "Un randonneur utilise déjà ce courriel."
        }

        require(motDePasse.isNotBlank()) {
            "Le mot de passe est obligatoire."
        }

        val randonneur = factory.create(donnees)

        check(randonneur.adhesion == StatutAdhesion.ACTIVE) {
            "Le nouveau randonneur doit avoir une adhésion active."
        }

        authFacade.creerCompte(
            randonneurId = randonneur.id,
            courriel = randonneur.courriel.valeur,
            motDePasse = motDePasse
        )

        repository.save(randonneur)

        invitation.marquerUtilise()
        invitations.save(invitation)

        eventPublisher.publish(RandonneurCree(randonneur.id))
        eventPublisher.publish(
            CodeInvitationUtilise(
                code = invitation.code,
                randonneurId = randonneur.id
            )
        )

        return randonneur.id
    }

    fun estAdmissible(id: UUID, difficulte: Int): Boolean {
        require(difficulte in 1..4) {
            "La difficulté doit être comprise entre 1 et 4."
        }

        val randonneur = repository.findById(id) ?: return false

        if (randonneur.adhesion != StatutAdhesion.ACTIVE) {
            return false
        }

        val rangNiveau = when (randonneur.niveau) {
            NiveauHabilete.DEBUTANT -> 1
            NiveauHabilete.INTERMEDIAIRE -> 2
            NiveauHabilete.AVANCE -> 3
            NiveauHabilete.EXPERT -> 4
        }

        return difficulte <= rangNiveau + 1
    }
}