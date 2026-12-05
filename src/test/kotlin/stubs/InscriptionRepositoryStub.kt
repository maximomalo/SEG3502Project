package stubs

import domain.registrations.Inscription
import domain.registrations.InscriptionRepository
import domain.registrations.StatutInscription
import java.util.UUID

class InscriptionRepositoryStub : InscriptionRepository {
    private val inscriptions = mutableMapOf<UUID, Inscription>()

    override fun findById(id: UUID): Inscription? {
        return inscriptions[id]
    }

    override fun findActive(
        randonneeId: UUID,
        randonneurId: UUID
    ): Inscription? {
        return inscriptions.values.find {
            it.randonneeId == randonneeId &&
                it.randonneurId == randonneurId &&
                it.statut != StatutInscription.ANNULEE
        }
    }

    override fun findWaiting(randonneeId: UUID): List<Inscription> {
        return inscriptions.values
            .filter {
                it.randonneeId == randonneeId &&
                    it.statut == StatutInscription.EN_ATTENTE
            }
            .sortedWith(
                compareBy<Inscription> { it.dateDemande.toInstant() }
                    .thenBy { it.positionAttente }
            )
    }

    override fun findConfirmed(randonneeId: UUID): List<Inscription> {
        return inscriptions.values.filter {
            it.randonneeId == randonneeId &&
                it.statut == StatutInscription.CONFIRMEE
        }
    }

    override fun countConfirmed(randonneeId: UUID): Int {
        return inscriptions.values.count {
            it.randonneeId == randonneeId &&
                it.statut == StatutInscription.CONFIRMEE
        }
    }

    override fun save(inscription: Inscription) {
        inscriptions[inscription.id] = inscription
    }
}
