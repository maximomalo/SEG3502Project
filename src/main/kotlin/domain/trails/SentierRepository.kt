package domain.trails

import java.util.UUID

interface SentierRepository {
    fun findById(id: UUID): Sentier?

    fun save(sentier: Sentier)

    fun findAll(): List<Sentier>
}
