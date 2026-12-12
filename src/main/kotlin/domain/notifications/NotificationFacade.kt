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
    private val eventPublisher: EventPublisher,
    private val randonneesRappels: domain.hikes.RandonneeFacade? = null,
    private val confirmesRappels: ((UUID) -> List<domain.registrations.Inscription>)? = null,
    private val sentiersRappels: domain.trails.SentierFacade? = null,
    private val serviceMeteo: application.services.ServiceMeteo? = null,
    private val fournirRandonneesRappels: (() -> domain.hikes.RandonneeFacade)? = null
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

    fun notifierAnnulation(
        participants: List<domain.registrations.Inscription>,
        motif: String
    ) {
        require(motif.isNotBlank()) {
            "Le motif d'annulation est obligatoire."
        }

        participants.forEach { inscription ->
            val randonneur = requireNotNull(
                randonneurs.findById(inscription.randonneurId)
            ) {
                "Randonneur introuvable."
            }

            envoyer(
                type = TypeNotification.ANNULATION,
                destinataireId = randonneur.id,
                courriel = randonneur.courriel.valeur,
                randonneeId = inscription.randonneeId,
                contenu = ContenuMessage(
                    objet = "Annulation de randonnée",
                    corps = "La randonnée ${inscription.randonneeId} " +
                        "est annulée. Motif : $motif"
                )
            )
        }
    }

    fun envoyerRappels(dateExecution: java.time.LocalDate) {
        val facadeRandonnees = checkNotNull(
            randonneesRappels ?: fournirRandonneesRappels?.invoke()
        ) {
            "La façade des randonnées doit être configurée."
        }
        val trouverParticipants = checkNotNull(confirmesRappels) {
            "La recherche des participants doit être configurée."
        }
        val facadeSentiers = checkNotNull(sentiersRappels) {
            "La façade des sentiers doit être configurée."
        }
        val meteo = checkNotNull(serviceMeteo) {
            "Le service météo doit être configuré."
        }

        val fuseau = java.time.ZoneId.of("America/Toronto")

        facadeRandonnees.trouverRandonneesDemain(dateExecution)
            .forEach { randonnee ->
                val participants = trouverParticipants(randonnee.id)

                if (participants.isNotEmpty()) {
                    val sentier = requireNotNull(
                        facadeSentiers.obtenirSentier(randonnee.sentierId)
                    ) {
                        "Sentier introuvable."
                    }

                    val debut = randonnee.dateDebut.withZoneSameInstant(fuseau)
                    val point = sentier.pointDepart
                    val descriptionPoint =
                        "${point.nom} (${point.latitude}, ${point.longitude})"

                    val previsions = try {
                        meteo.previsions(
                            descriptionPoint,
                            debut.toLocalDate()
                        )
                    } catch (exception: Exception) {
                        null
                    }

                    val avertissements = mutableListOf<String>()

                    if (previsions?.pluie == true) {
                        avertissements.add("Avertissement : pluie prévue.")
                    }
                    if (previsions?.neige == true) {
                        avertissements.add("Avertissement : neige prévue.")
                    }

                    val corps = listOf(
                        "Rappel : ${randonnee.titre}",
                        "Date : ${debut.toLocalDate()}",
                        "Heure : ${debut.toLocalTime()}",
                        "Sentier : ${sentier.nom}",
                        "Point de départ : $descriptionPoint"
                    ).plus(avertissements).joinToString("\n")

                    participants.forEach { inscription ->
                        val membre = requireNotNull(
                            randonneurs.findById(inscription.randonneurId)
                        ) {
                            "Randonneur introuvable."
                        }

                        envoyer(
                            type = TypeNotification.RAPPEL,
                            destinataireId = membre.id,
                            courriel = membre.courriel.valeur,
                            randonneeId = randonnee.id,
                            contenu = ContenuMessage(
                                objet = "Rappel de randonnée",
                                corps = corps
                            )
                        )
                    }
                }
            }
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
