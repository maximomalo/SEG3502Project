package infrastructure.persistence

import domain.registrations.*
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

@Repository
@Transactional(readOnly = true)
class JdbcInscriptionRepository(
    private val jdbc: JdbcTemplate,
    private val clock: Clock
) : InscriptionRepository {

    private fun date(rs: ResultSet, colonne: String): ZonedDateTime {
        return rs.getObject(
            colonne,
            OffsetDateTime::class.java
        ).atZoneSameInstant(ZoneId.of("America/Toronto"))
    }

    private fun lire(rs: ResultSet): Inscription {
        val id = rs.getObject("id", UUID::class.java)

        val historique = jdbc.query(
            """
            SELECT * FROM inscription_changements
            WHERE inscription_id = ?
            ORDER BY ordre
            """.trimIndent(),
            { resultat, _ ->
                HistoriqueInscription(
                    id = resultat.getObject("id", UUID::class.java),
                    statutAvant = StatutInscription.valueOf(
                        resultat.getString("statut_avant")
                    ),
                    statutApres = StatutInscription.valueOf(
                        resultat.getString("statut_apres")
                    ),
                    dateHeure = date(resultat, "date_heure")
                )
            },
            id
        )

        val position = rs.getInt("position_attente")
        val positionNullable = if (rs.wasNull()) null else position

        return Inscription(
            id = id,
            randonneeId = rs.getObject("randonnee_id", UUID::class.java),
            randonneurId = rs.getObject("randonneur_id", UUID::class.java),
            dateDemande = date(rs, "date_demande"),
            statutInitial = StatutInscription.valueOf(
                rs.getString("statut")
            ),
            positionInitiale = positionNullable,
            clock = clock,
            historiqueInitial = historique
        )
    }

    override fun findById(id: UUID): Inscription? {
        return jdbc.query(
            "SELECT * FROM inscriptions WHERE id = ?",
            { rs, _ -> lire(rs) },
            id
        ).firstOrNull()
    }

    override fun findActive(
        randonneeId: UUID,
        randonneurId: UUID
    ): Inscription? {
        return jdbc.query(
            """
            SELECT * FROM inscriptions
            WHERE randonnee_id = ?
              AND randonneur_id = ?
              AND statut IN ('CONFIRMEE', 'EN_ATTENTE')
            """.trimIndent(),
            { rs, _ -> lire(rs) },
            randonneeId,
            randonneurId
        ).firstOrNull()
    }

    override fun findWaiting(randonneeId: UUID): List<Inscription> {
        return jdbc.query(
            """
            SELECT * FROM inscriptions
            WHERE randonnee_id = ? AND statut = 'EN_ATTENTE'
            ORDER BY date_demande, position_attente, id
            """.trimIndent(),
            { rs, _ -> lire(rs) },
            randonneeId
        )
    }

    override fun findConfirmed(randonneeId: UUID): List<Inscription> {
        return jdbc.query(
            """
            SELECT * FROM inscriptions
            WHERE randonnee_id = ? AND statut = 'CONFIRMEE'
            ORDER BY date_demande, id
            """.trimIndent(),
            { rs, _ -> lire(rs) },
            randonneeId
        )
    }

    override fun countConfirmed(randonneeId: UUID): Int {
        return jdbc.queryForObject(
            """
            SELECT COUNT(*) FROM inscriptions
            WHERE randonnee_id = ? AND statut = 'CONFIRMEE'
            """.trimIndent(),
            Int::class.javaObjectType,
            randonneeId
        ) ?: 0
    }

    @Transactional
    override fun save(inscription: Inscription) {
        jdbc.update(
            """
            INSERT INTO inscriptions (
                id, randonnee_id, randonneur_id,
                date_demande, statut, position_attente
            )
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                statut = EXCLUDED.statut,
                position_attente = EXCLUDED.position_attente
            """.trimIndent(),
            inscription.id,
            inscription.randonneeId,
            inscription.randonneurId,
            inscription.dateDemande.toOffsetDateTime(),
            inscription.statut.name,
            inscription.positionAttente
        )

        inscription.changementsStatut.forEach { changement ->
            jdbc.update(
                """
                INSERT INTO inscription_changements (
                    id, inscription_id, statut_avant,
                    statut_apres, date_heure
                )
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (id) DO NOTHING
                """.trimIndent(),
                changement.id,
                inscription.id,
                changement.statutAvant.name,
                changement.statutApres.name,
                changement.dateHeure.toOffsetDateTime()
            )
        }
    }
}
