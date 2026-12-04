package domain.trails

import java.util.UUID

class SentierFacade(
    private val repository: SentierRepository
) {
    fun obtenirSentier(id: UUID): Sentier? {
        return repository.findById(id)
    }
}
