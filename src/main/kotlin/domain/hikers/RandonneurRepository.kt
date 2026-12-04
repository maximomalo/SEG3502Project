package domain.hikers

import java.util.UUID

interface RandonneurRepository {
    fun findById(id: UUID): Randonneur?

    fun findByCourriel(courriel: Courriel): Randonneur?

    fun save(randonneur: Randonneur)
}
