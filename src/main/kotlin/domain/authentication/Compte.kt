package domain.authentication

import java.util.UUID

class Compte(
    val id: UUID,
    val randonneurId: UUID,
    val courriel: String,
    val motDePasseHash: String,
    rolesInitiaux: Set<Role>,
    val actif: Boolean = true
) {
    private val rolesInternes = rolesInitiaux.toSet()

    val roles: Set<Role>
        get() = rolesInternes.toSet()

    init {
        require(courriel.isNotBlank()) {
            "Le courriel est obligatoire."
        }
        require(motDePasseHash.isNotBlank()) {
            "Le mot de passe haché est obligatoire."
        }
        require(rolesInternes.isNotEmpty()) {
            "Un compte doit posséder au moins un rôle."
        }
    }
}
