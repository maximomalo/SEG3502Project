package stubs

import domain.authentication.Compte
import domain.authentication.CompteRepository

class CompteRepositoryStub : CompteRepository {
    private val comptes = mutableMapOf<String, Compte>()

    override fun findByCourriel(courriel: String): Compte? {
        return comptes[courriel.lowercase(java.util.Locale.ROOT)]
    }

    override fun save(compte: Compte) {
        comptes[compte.courriel.lowercase(java.util.Locale.ROOT)] = compte
    }
}
