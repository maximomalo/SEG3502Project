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

    fun mettreAJourCourriel(
        actorId: UUID,
        randonneurId: UUID,
        nouveauCourriel: String
    ) {
        verifierModificationProfil(actorId, randonneurId)

        val compte = requireNotNull(
            repository.findByRandonneurId(randonneurId)
        ) {
            "Compte du randonneur introuvable."
        }

        val autreCompte = repository.findByCourriel(nouveauCourriel)

        require(autreCompte == null || autreCompte.id == compte.id) {
            "Un compte utilise déjà ce courriel."
        }

        compte.modifierCourriel(nouveauCourriel)
        repository.save(compte)
    }

    fun attribuerRoleOrganisateur(
        actorId: UUID,
        randonneurId: UUID
    ) {
        verifierAdministrateur(actorId)

        val compte = requireNotNull(
            repository.findByRandonneurId(randonneurId)
        ) {
            "Compte du randonneur introuvable."
        }

        compte.ajouterRole(Role.ORGANISATEUR)
        repository.save(compte)
    }

    fun estOrganisateur(randonneurId: UUID): Boolean {
        val compte = repository.findByRandonneurId(randonneurId)
            ?: return false

        return compte.actif && Role.ORGANISATEUR in compte.roles
    }

    fun verifierAnnulationRandonnee(
        actorId: UUID,
        organisateurId: UUID
    ) {
        val compte = requireNotNull(repository.findById(actorId)) {
            "Compte utilisateur introuvable."
        }

        require(compte.actif) {
            "Le compte utilisateur est inactif."
        }

        val administrateur = Role.ADMINISTRATEUR in compte.roles

        val organisateurResponsable =
            Role.ORGANISATEUR in compte.roles &&
                compte.randonneurId == organisateurId

        require(administrateur || organisateurResponsable) {
            "Seul l'organisateur responsable ou un administrateur peut annuler."
        }
    }

    fun authentifier(
        courriel: String,
        motDePasse: String
    ): Compte? {
        val compte = repository.findByCourriel(courriel)
            ?: return null

        if (
            !serviceHachage.verifier(
                motDePasse,
                compte.motDePasseHash
            )
        ) {
            return null
        }

        return compte.takeIf { it.actif }
    }

    fun autoriser(compteId: UUID, role: Role): Boolean {
        val compte = repository.findById(compteId) ?: return false

        return compte.actif && role in compte.roles
    }

    fun verifierModificationProfil(
        actorId: UUID,
        randonneurId: UUID
    ) {
        val compte = requireNotNull(repository.findById(actorId)) {
            "Compte utilisateur introuvable."
        }

        require(compte.actif) {
            "Le compte utilisateur est inactif."
        }

        val estAdministrateur = Role.ADMINISTRATEUR in compte.roles
        val estProprietaire =
            compte.randonneurId == randonneurId &&
                Role.RANDONNEUR in compte.roles

        require(estAdministrateur || estProprietaire) {
            "Vous ne pouvez modifier que votre propre profil."
        }
    }

    fun verifierAdministrateur(actorId: UUID) {
        require(autoriser(actorId, Role.ADMINISTRATEUR)) {
            "Cette opération est réservée aux administrateurs."
        }
    }
}
