package domain.authentication

import java.util.UUID

class Compte(
    val id: UUID,
    val randonneurId: UUID,
    courriel: String,
    val motDePasseHash: String,
    rolesInitiaux: Set<Role>,
    val actif: Boolean = true
) {
    var courriel: String = courriel
        private set

    private val rolesInternes = rolesInitiaux.toMutableSet()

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

    fun modifierCourriel(nouveauCourriel: String) {
        require(nouveauCourriel.isNotBlank()) {
            "Le courriel est obligatoire."
        }
        courriel = nouveauCourriel
    }

    fun ajouterRole(role: Role) {
        rolesInternes.add(role)
    }
}
