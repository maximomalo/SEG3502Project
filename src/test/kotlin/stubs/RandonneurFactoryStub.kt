package stubs

import domain.hikers.InscriptionCompte
import domain.hikers.Randonneur
import domain.hikers.RandonneurFactory
import domain.hikers.StatutAdhesion
import java.util.UUID

class RandonneurFactoryStub : RandonneurFactory {
    override fun create(donnees: InscriptionCompte): Randonneur {
        return Randonneur(
            id = UUID.randomUUID(),
            courrielInitial = donnees.courriel,
            nomInitial = donnees.nom,
            dateNaissance = donnees.dateNaissance,
            niveauInitial = donnees.niveau,
            adhesionInitiale = StatutAdhesion.ACTIVE,
            contactUrgenceInitial = donnees.contactUrgence,
            decharge = donnees.decharge
        )
    }
}
