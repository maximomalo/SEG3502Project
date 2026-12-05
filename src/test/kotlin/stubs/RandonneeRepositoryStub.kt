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

    override fun findVisibles(
        criteres: domain.hikes.CriteresRecherche
    ): List<Randonnee> {
        val fuseau = java.time.ZoneId.of("America/Toronto")

        return randonnees.values.filter { randonnee ->
            val visible =
                randonnee.statut == domain.hikes.StatutRandonnee.OUVERTE ||
                    randonnee.statut == domain.hikes.StatutRandonnee.COMPLETE

            val bonSentier =
                criteres.sentierId == null ||
                    randonnee.sentierId == criteres.sentierId

            val bonneDate =
                criteres.date == null ||
                    randonnee.dateDebut
                        .withZoneSameInstant(fuseau)
                        .toLocalDate() == criteres.date

            visible && bonSentier && bonneDate
        }
    }
}