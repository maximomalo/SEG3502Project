package stubs

import domain.authentication.Compte
import domain.authentication.CompteRepository
import java.util.UUID

class CompteRepositoryStub : CompteRepository {
    private val comptes = mutableMapOf<UUID, Compte>()

    override fun findById(id: UUID): Compte? {
        return comptes[id]
    }

    override fun findByRandonneurId(randonneurId: UUID): Compte? {
        return comptes.values.find {
            it.randonneurId == randonneurId
        }
    }

    override fun findByCourriel(courriel: String): Compte? {
        return comptes.values.find {
            it.courriel.equals(courriel, ignoreCase = true)
        }
    }

    override fun save(compte: Compte) {
        comptes[compte.id] = compte
    }
}
