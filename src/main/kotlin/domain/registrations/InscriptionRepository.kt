package domain.registrations

import java.util.UUID

interface InscriptionRepository {
    fun findById(id: UUID): Inscription?

    fun findActive(
        randonneeId: UUID,
        randonneurId: UUID
    ): Inscription?

    fun findWaiting(randonneeId: UUID): List<Inscription>

    fun findConfirmed(randonneeId: UUID): List<Inscription>

    fun countConfirmed(randonneeId: UUID): Int

    fun save(inscription: Inscription)
}
