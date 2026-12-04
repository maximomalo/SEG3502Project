package domain.notifications

import application.services.EventPublisher
import application.services.ServiceCourriel
import domain.hikers.RandonneurRepository
import domain.registrations.InscriptionRepository
import domain.registrations.StatutInscription
import java.util.UUID

class NotificationFacade(
    private val repository: NotificationRepository,
    private val factory: NotificationFactory,
    private val serviceCourriel: ServiceCourriel,
    private val inscriptions: InscriptionRepository,
    private val randonneurs: RandonneurRepository,
    private val eventPublisher: EventPublisher
) {
    fun notifierResultat(inscriptionId: UUID) {
        val inscription = requireNotNull(
            inscriptions.findById(inscriptionId)
        ) {
            "Inscription introuvable."
        }

        val randonneur = requireNotNull(
            randonneurs.findById(inscription.randonneurId)
        ) {
            "Randonneur introuvable."
        }

        val type: TypeNotification
        val contenu: ContenuMessage

        when (inscription.statut) {
            StatutInscription.CONFIRMEE -> {
                type = TypeNotification.INSCRIPTION
                contenu = ContenuMessage(
                    objet = "Confirmation d'inscription",
                    corps = "Votre inscription à la randonnée " +
                        "${inscription.randonneeId} est confirmée."
                )
            }

            StatutInscription.EN_ATTENTE -> {
                type = TypeNotification.ATTENTE
                contenu = ContenuMessage(
                    objet = "Inscription sur la liste d'attente",
                    corps = "Pour la randonnée ${inscription.randonneeId}, " +
                        "votre position dans la liste d'attente est " +
                        "${inscription.positionAttente}."
                )
            }

            StatutInscription.ANNULEE -> {
                type = TypeNotification.ANNULATION
                contenu = ContenuMessage(
                    objet = "Annulation d'inscription",
                    corps = "Votre inscription à la randonnée " +
                        "${inscription.randonneeId} est annulée."
                )
            }
        }

        envoyer(
            type = type,
            destinataireId = randonneur.id,
            courriel = randonneur.courriel.valeur,
            randonneeId = inscription.randonneeId,
            contenu = contenu
        )
    }

    private fun envoyer(
        type: TypeNotification,
        destinataireId: UUID,
        courriel: String,
        randonneeId: UUID,
        contenu: ContenuMessage
    ) {
        val notification = factory.create(
            type,
            destinataireId,
            randonneeId,
            contenu
        )

        repository.save(notification)
        eventPublisher.publish(NotificationCreee(notification.id))

        val succes = try {
            serviceCourriel.envoyer(courriel, contenu)
        } catch (exception: Exception) {
            notification.marquerEchec(exception.message)
            repository.save(notification)
            eventPublisher.publish(EnvoiEchoue(notification.id))
            return
        }

        if (succes) {
            notification.marquerEnvoye()
        } else {
            notification.marquerEchec("Envoi refusé par le service de courriel.")
        }

        repository.save(notification)

        if (succes) {
            eventPublisher.publish(NotificationEnvoyee(notification.id))
        } else {
            eventPublisher.publish(EnvoiEchoue(notification.id))
        }
    }
}
