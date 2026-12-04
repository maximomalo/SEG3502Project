package stubs

import domain.hikers.Courriel
import domain.hikers.Randonneur
import domain.hikers.RandonneurRepository
import java.util.UUID

class RandonneurRepositoryStub : RandonneurRepository {
    private val randonneurs = mutableMapOf<UUID, Randonneur>()

    override fun findById(id: UUID): Randonneur? {
        return randonneurs[id]
    }

    override fun findByCourriel(courriel: Courriel): Randonneur? {
        return randonneurs.values.find {
            it.courriel.valeur.equals(
                courriel.valeur,
                ignoreCase = true
            )
        }
    }

    override fun save(randonneur: Randonneur) {
        randonneurs[randonneur.id] = randonneur
    }
}
