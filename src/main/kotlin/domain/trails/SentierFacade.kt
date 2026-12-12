package domain.trails

import application.services.EventPublisher
import application.services.SourceSentiersCCN
import java.time.LocalDate
import java.util.UUID

class SentierFacade(
    private val repository: SentierRepository,
    private val sourceCCN: SourceSentiersCCN? = null,
    private val eventPublisher: EventPublisher? = null
) {
    fun obtenirSentier(id: UUID): Sentier? {
        return repository.findById(id)
    }

    fun verifierOuverture(id: UUID, date: LocalDate): Boolean {
        if (sourceCCN != null) {
            synchroniserCCN()
        }

        val sentier = repository.findById(id) ?: return false
        return sentier.estAccessible(date)
    }

    fun synchroniserCCN(): Boolean {
        val source = sourceCCN ?: return false

        val publisher = checkNotNull(eventPublisher) {
            "Un émetteur d'événements est requis pour synchroniser la CCN."
        }

        val nouveauxSentiers = try {
            source.recupererSentiers().map { donnees ->
                Sentier(
                    id = donnees.id,
                    identifiantCCN = donnees.identifiantCCN,
                    nom = donnees.nom,
                    difficulte = donnees.difficulte,
                    randonneePermise = donnees.randonneePermise,
                    saisonsOuverture = donnees.saisonsOuverture,
                    derniereActualisation = donnees.derniereActualisation,
                    pointDepart = donnees.pointDepart,
                    periodesOuverture = donnees.periodesOuverture
                )
            }
        } catch (exception: Exception) {
            return false
        }

        nouveauxSentiers.forEach { sentier ->
            repository.save(sentier)
            publisher.publish(SentierActualise(sentier.id))
        }

        return true
    }

    fun lister(): List<Sentier> {
        return repository.findAll()
    }
}
