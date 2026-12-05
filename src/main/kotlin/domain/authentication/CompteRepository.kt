package domain.authentication

import java.util.UUID

interface CompteRepository {
    fun findById(id: UUID): Compte?

    fun findByRandonneurId(randonneurId: UUID): Compte?

    fun findByCourriel(courriel: String): Compte?

    fun save(compte: Compte)
}
