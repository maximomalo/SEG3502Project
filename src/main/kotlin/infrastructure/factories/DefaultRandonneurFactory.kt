package infrastructure.factories

import domain.hikers.InscriptionCompte
import domain.hikers.Randonneur
import domain.hikers.RandonneurFactory
import domain.hikers.StatutAdhesion
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class DefaultRandonneurFactory : RandonneurFactory {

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
