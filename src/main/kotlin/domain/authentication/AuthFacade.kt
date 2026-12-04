package domain.authentication

import application.services.ServiceHachage
import java.util.UUID

class AuthFacade(
    private val repository: CompteRepository,
    private val serviceHachage: ServiceHachage
) {
    fun creerCompte(
        randonneurId: UUID,
        courriel: String,
        motDePasse: String
    ): UUID {
        require(motDePasse.isNotBlank()) {
            "Le mot de passe est obligatoire."
        }

        require(repository.findByCourriel(courriel) == null) {
            "Un compte utilise déjà ce courriel."
        }

        val compte = Compte(
            id = UUID.randomUUID(),
            randonneurId = randonneurId,
            courriel = courriel,
            motDePasseHash = serviceHachage.hacher(motDePasse),
            rolesInitiaux = setOf(Role.RANDONNEUR)
        )

        repository.save(compte)

        return compte.id
    }
}
