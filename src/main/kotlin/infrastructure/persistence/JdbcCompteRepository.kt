package infrastructure.persistence

import domain.authentication.Compte
import domain.authentication.CompteRepository
import domain.authentication.Role
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.util.UUID

@Repository
class JdbcCompteRepository(
    private val jdbc: JdbcTemplate
) : CompteRepository {

    override fun findById(id: UUID): Compte? {
        return jdbc.query(
            "SELECT * FROM comptes WHERE id = ?",
            { rs, _ -> lireCompte(rs) },
            id
        ).firstOrNull()
    }

    override fun findByRandonneurId(randonneurId: UUID): Compte? {
        return jdbc.query(
            "SELECT * FROM comptes WHERE randonneur_id = ?",
            { rs, _ -> lireCompte(rs) },
            randonneurId
        ).firstOrNull()
    }

    override fun findByCourriel(courriel: String): Compte? {
        return jdbc.query(
            "SELECT * FROM comptes WHERE LOWER(courriel) = LOWER(?)",
            { rs, _ -> lireCompte(rs) },
            courriel
        ).firstOrNull()
    }

    private fun lireCompte(rs: ResultSet): Compte {
        val id = rs.getObject("id", UUID::class.java)

        val roles = jdbc.query(
            "SELECT role FROM compte_roles WHERE compte_id = ?",
            { resultat, _ ->
                Role.valueOf(resultat.getString("role"))
            },
            id
        ).toSet()

        return Compte(
            id = id,
            randonneurId = rs.getObject(
                "randonneur_id",
                UUID::class.java
            ),
            courriel = rs.getString("courriel"),
            motDePasseHash = rs.getString("mot_de_passe_hash"),
            rolesInitiaux = roles,
            actif = rs.getBoolean("actif")
        )
    }

    @Transactional
    override fun save(compte: Compte) {
        jdbc.update(
            """
            INSERT INTO comptes (
                id, randonneur_id, courriel, mot_de_passe_hash, actif
            )
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                courriel = EXCLUDED.courriel,
                mot_de_passe_hash = EXCLUDED.mot_de_passe_hash,
                actif = EXCLUDED.actif
            """.trimIndent(),
            compte.id,
            compte.randonneurId,
            compte.courriel,
            compte.motDePasseHash,
            compte.actif
        )

        jdbc.update(
            "DELETE FROM compte_roles WHERE compte_id = ?",
            compte.id
        )

        compte.roles.forEach { role ->
            jdbc.update(
                "INSERT INTO compte_roles (compte_id, role) VALUES (?, ?)",
                compte.id,
                role.name
            )
        }
    }
}
