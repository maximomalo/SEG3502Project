package domain.registrations

import application.services.EventPublisher
import domain.hikers.RandonneurFacade
import domain.hikes.RandonneeFacade
import domain.hikes.StatutRandonnee
import domain.notifications.NotificationFacade
import domain.trails.SentierFacade
import java.time.Clock
import java.time.Instant
import java.util.UUID

class InscriptionFacade(
    private val repository: InscriptionRepository,
    private val factory: InscriptionFactory,
    private val randonneurs: RandonneurFacade,
    private val randonnees: RandonneeFacade,
    private val sentiers: SentierFacade,
    private val notifications: NotificationFacade,
    private val eventPublisher: EventPublisher,
    private val clock: Clock = Clock.systemUTC()
) {
    fun annuler(
        inscriptionId: UUID,
        randonneurId: UUID
    ) {
        val reference = requireNotNull(repository.findById(inscriptionId)) {
            "Inscription introuvable."
        }
        require(reference.randonneurId == randonneurId) {
            "Vous ne pouvez annuler que votre propre inscription."
        }
        randonnees.verifierAvantDateLimite(reference.randonneeId)
        val inscription = requireNotNull(repository.findById(inscriptionId)) {
            "Inscription introuvable."
        }

        require(inscription.randonneurId == randonneurId) {
            "Vous ne pouvez annuler que votre propre inscription."
        }

        require(inscription.statut != StatutInscription.ANNULEE) {
            "Cette inscription est déjà annulée."
        }

        val randonneeId = inscription.randonneeId
        randonnees.verifierAvantDateLimite(randonneeId)

        val etaitConfirmee =
            inscription.statut == StatutInscription.CONFIRMEE

        val attente = if (etaitConfirmee) {
            repository.findWaiting(randonneeId)
        } else {
            emptyList()
        }

        val difficulte = if (attente.isNotEmpty()) {
            val randonnee = randonnees.obtenir(randonneeId)

            requireNotNull(
                sentiers.obtenirSentier(randonnee.sentierId)
            ) {
                "Sentier introuvable."
            }.difficulte.rang
        } else {
            null
        }

        enregistrerAnnulation(inscription)

        if (etaitConfirmee) {
            for (candidat in attente) {
                val admissible = randonneurs.estAdmissible(
                    candidat.randonneurId,
                    requireNotNull(difficulte)
                )

                if (admissible) {
                    candidat.confirmer()
                    repository.save(candidat)

                    eventPublisher.publish(
                        InscriptionConfirmee(
                            inscriptionId = candidat.id,
                            randonneeId = candidat.randonneeId,
                            randonneurId = candidat.randonneurId
                        )
                    )

                    notifications.notifierResultat(candidat.id)
                    break
                } else {
                    enregistrerAnnulation(candidat)
                    notifications.notifierResultat(candidat.id)
                }
            }

            val randonnee = randonnees.obtenir(randonneeId)

            if (
                repository.countConfirmed(randonneeId) < randonnee.capacite &&
                randonnee.statut == StatutRandonnee.COMPLETE
            ) {
                randonnees.marquerOuverte(randonneeId)
            }
        }

        recalculerPositions(randonneeId)
    }

    private fun enregistrerAnnulation(inscription: Inscription) {
        inscription.annuler()
        repository.save(inscription)

        eventPublisher.publish(
            InscriptionAnnulee(
                inscriptionId = inscription.id,
                randonneeId = inscription.randonneeId,
                randonneurId = inscription.randonneurId
            )
        )
    }

    private fun recalculerPositions(randonneeId: UUID) {
        val attente = repository.findWaiting(randonneeId)

        attente.forEachIndexed { index, inscription ->
            val anciennePosition = requireNotNull(
                inscription.positionAttente
            )
            val nouvellePosition = index + 1

            if (anciennePosition != nouvellePosition) {
                inscription.mettreEnAttente(nouvellePosition)
                repository.save(inscription)

                eventPublisher.publish(
                    PositionAttenteModifiee(
                        inscriptionId = inscription.id,
                        anciennePosition = anciennePosition,
                        nouvellePosition = nouvellePosition
                    )
                )
            }
        }
    }

    fun annulerPourRandonnee(randonneeId: UUID): List<Inscription> {
        require(
            randonnees.obtenir(randonneeId).statut ==
                StatutRandonnee.ANNULEE
        ) {
            "La randonnée doit être annulée avant ses inscriptions."
        }

        val inscriptionsActives =
            repository.findConfirmed(randonneeId) +
                repository.findWaiting(randonneeId)

        inscriptionsActives.forEach { inscription ->
            enregistrerAnnulation(inscription)
        }

        return inscriptionsActives
    }

    fun inscrire(
        randonneeId: UUID,
        randonneurId: UUID
    ): UUID {
        val randonnee = randonnees.obtenir(randonneeId)

        require(
            randonnee.statut == StatutRandonnee.OUVERTE ||
                randonnee.statut == StatutRandonnee.COMPLETE
        ) {
            "La randonnée n'accepte plus d'inscriptions."
        }

        require(
            Instant.now(clock).isBefore(
                randonnee.dateLimite.toInstant()
            )
        ) {
            "La date limite d'inscription est atteinte."
        }

        require(randonnee.capacite > 0) {
            "La capacité de la randonnée doit être positive."
        }

        val sentier = requireNotNull(
            sentiers.obtenirSentier(randonnee.sentierId)
        ) {
            "Sentier introuvable."
        }

        require(
            randonneurs.estAdmissible(
                randonneurId,
                sentier.difficulte.rang
            )
        ) {
            "Adhésion inactive ou niveau insuffisant."
        }

        require(
            repository.findActive(
                randonneeId,
                randonneurId
            ) == null
        ) {
            "Une inscription confirmée ou en attente existe déjà."
        }

        val nombreConfirmes = repository.countConfirmed(randonneeId)

        val inscription = factory.create(
            randonneeId,
            randonneurId
        )

        if (nombreConfirmes < randonnee.capacite) {
            inscription.confirmer()
            repository.save(inscription)

            eventPublisher.publish(
                InscriptionConfirmee(
                    inscriptionId = inscription.id,
                    randonneeId = randonneeId,
                    randonneurId = randonneurId
                )
            )

            if (nombreConfirmes + 1 == randonnee.capacite) {
                randonnees.marquerComplete(randonneeId)
            }
        } else {
            val position = repository.findWaiting(randonneeId).size + 1

            inscription.mettreEnAttente(position)
            repository.save(inscription)

            eventPublisher.publish(
                InscriptionAjouteeAttente(
                    inscriptionId = inscription.id,
                    randonneeId = randonneeId,
                    randonneurId = randonneurId,
                    position = position
                )
            )
        }

        notifications.notifierResultat(inscription.id)

        return inscription.id
    }

    fun trouverConfirmes(randonneeId: UUID): List<Inscription> {
        return repository.findConfirmed(randonneeId)
    }
}
