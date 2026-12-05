package domain.hikes

import java.time.LocalDate
import java.util.UUID

interface RandonneeRepository {
    fun findById(id: UUID): Randonnee?

    fun save(randonnee: Randonnee)

    fun findForTomorrow(date: LocalDate): List<Randonnee>

    fun findVisibles(criteres: CriteresRecherche): List<Randonnee>
}