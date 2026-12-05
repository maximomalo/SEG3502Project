package stubs

import domain.hikes.DonneesRandonnee
import domain.hikes.Randonnee
import domain.hikes.RandonneeFactory
import domain.hikes.StatutRandonnee
import java.time.Clock
import java.util.UUID

class RandonneeFactoryStub(
    private val clock: Clock = Clock.systemUTC()
) : RandonneeFactory {

    override fun create(donnees: DonneesRandonnee): Randonnee {
        return Randonnee(
            id = UUID.randomUUID(),
            titre = donnees.titre,
            description = donnees.description,
            sentierId = donnees.sentierId,
            organisateurId = donnees.organisateurId,
            dateDebut = donnees.dateDebut,
            duree = donnees.duree,
            capacite = donnees.capacite,
            dateLimite = donnees.dateLimite,
            statutInitial = StatutRandonnee.OUVERTE,
            clock = clock
        )
    }
}
