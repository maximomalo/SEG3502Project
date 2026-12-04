package domain.authentication

interface CompteRepository {
    fun findByCourriel(courriel: String): Compte?

    fun save(compte: Compte)
}
