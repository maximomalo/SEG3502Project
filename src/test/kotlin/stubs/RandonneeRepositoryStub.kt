package stubs

import domain.hikes.Randonnee
import domain.hikes.RandonneeRepository
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class RandonneeRepositoryStub : RandonneeRepository {
    private val randonnees = mutableMapOf<UUID, Randonnee>()

    var nombreSauvegardes = 0
        private set

    override fun findById(id: UUID): Randonnee? {
        return randonnees[id]
    }

    override fun save(randonnee: Randonnee) {
        randonnees[randonnee.id] = randonnee
        nombreSauvegardes++
    }

    override fun findForTomorrow(date: LocalDate): List<Randonnee> {
        val demain = date.plusDays(1)
        val fuseau = ZoneId.of("America/Toronto")

        return randonnees.values.filter {
            it.dateDebut.withZoneSameInstant(fuseau).toLocalDate() == demain
        }
    }
}