package stubs

import domain.trails.Sentier
import domain.trails.SentierRepository
import java.util.UUID

class SentierRepositoryStub : SentierRepository {
    private val sentiers = mutableMapOf<UUID, Sentier>()

    override fun findById(id: UUID): Sentier? {
        return sentiers[id]
    }

    override fun save(sentier: Sentier) {
        sentiers[sentier.id] = sentier
    }

    override fun findAll(): List<Sentier> {
        return sentiers.values.toList()
    }
}
