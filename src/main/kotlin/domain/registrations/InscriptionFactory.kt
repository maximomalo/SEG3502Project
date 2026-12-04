package domain.registrations

import java.util.UUID

interface InscriptionFactory {
    fun create(
        randonneeId: UUID,
        randonneurId: UUID
    ): Inscription
}
