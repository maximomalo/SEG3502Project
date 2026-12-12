package infrastructure.persistence

import domain.hikes.*
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionSynchronizationManager
import java.sql.ResultSet
import java.time.Clock
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

@Repository
class JdbcRandonneeRepository(
    private val jdbc: JdbcTemplate,
    private val clock: Clock
) : RandonneeRepository {

    private val fuseau = ZoneId.of("America/Toronto")

    private fun lireDate(
        rs: ResultSet,
        colonne: String
    ): ZonedDateTime {
        return rs.getObject(
            colonne,
            OffsetDateTime::class.java
        ).atZoneSameInstant(fuseau)
    }

    private fun lireRandonnee(rs: ResultSet): Randonnee {
        val id = rs.getObject("id", UUID::class.java)

        val historique = jdbc.query(
            """
            SELECT *
            FROM randonnee_changements
            WHERE randonnee_id = ?
            ORDER BY ordre
            """.trimIndent(),
            { resultat, _ ->
                ChangementStatut(
                    id = resultat.getObject("id", UUID::class.java),
                    ancienStatut = resultat.getString("ancien_statut")
                        ?.let { StatutRandonnee.valueOf(it) },
                    nouveauStatut = StatutRandonnee.valueOf(
                        resultat.getString("nouveau_statut")
                    ),
                    dateHeure = lireDate(resultat, "date_heure"),
                    auteurId = resultat.getObject(
                        "auteur_id",
                        UUID::class.java
                    ),
                    motif = resultat.getString("motif")
                )
            },
            id
        )

        return Randonnee(
            id = id,
            titre = rs.getString("titre"),
            description = rs.getString("description"),
            sentierId = rs.getObject("sentier_id", UUID::class.java),
            organisateurId = rs.getObject(
                "organisateur_id",
                UUID::class.java
            ),
            dateDebut = lireDate(rs, "date_debut"),
            duree = rs.getInt("duree"),
            capacite = rs.getInt("capacite"),
            dateLimite = lireDate(rs, "date_limite"),
            statutInitial = StatutRandonnee.valueOf(
                rs.getString("statut")
            ),
            clock = clock,
            historiqueInitial = historique
        )
    }

    @Transactional(readOnly = true)
    override fun findById(id: UUID): Randonnee? {
        val transactionEcriture =
            TransactionSynchronizationManager.isActualTransactionActive() &&
                !TransactionSynchronizationManager.isCurrentTransactionReadOnly()

        val verrou = if (transactionEcriture) " FOR UPDATE" else ""

        return jdbc.query(
            "SELECT * FROM randonnees WHERE id = ?$verrou",
            { rs, _ -> lireRandonnee(rs) },
            id
        ).firstOrNull()
    }

    @Transactional(readOnly = true)
    override fun findForTomorrow(date: LocalDate): List<Randonnee> {
        val debut = date.plusDays(1)
            .atStartOfDay(fuseau)
            .toOffsetDateTime()

        val fin = date.plusDays(2)
            .atStartOfDay(fuseau)
            .toOffsetDateTime()

        return jdbc.query(
            """
            SELECT *
            FROM randonnees
            WHERE date_debut >= ? AND date_debut < ?
            ORDER BY date_debut, id
            """.trimIndent(),
            { rs, _ -> lireRandonnee(rs) },
            debut,
            fin
        )
    }

    @Transactional(readOnly = true)
    override fun findVisibles(
        criteres: CriteresRecherche
    ): List<Randonnee> {
        val sql = StringBuilder(
            """
            SELECT r.*
            FROM randonnees r
            JOIN sentiers s ON s.id = r.sentier_id
            WHERE r.statut IN ('OUVERTE', 'COMPLETE')
            """.trimIndent()
        )
        val parametres = mutableListOf<Any>()

        criteres.sentierId?.let {
            sql.append(" AND r.sentier_id = ?")
            parametres.add(it)
        }

        criteres.date?.let {
            val debut = it.atStartOfDay(fuseau).toOffsetDateTime()
            val fin = it.plusDays(1)
                .atStartOfDay(fuseau)
                .toOffsetDateTime()

            sql.append(" AND r.date_debut >= ? AND r.date_debut < ?")
            parametres.add(debut)
            parametres.add(fin)
        }

        criteres.difficulte?.let {
            sql.append(" AND s.difficulte = ?")
            parametres.add(it.name)
        }

        sql.append(" ORDER BY r.date_debut, r.id")

        return jdbc.query(
            sql.toString(),
            { rs, _ -> lireRandonnee(rs) },
            *parametres.toTypedArray()
        )
    }

    @Transactional
    override fun save(randonnee: Randonnee) {
        jdbc.update(
            """
            INSERT INTO randonnees (
                id, titre, description, sentier_id,
                organisateur_id, date_debut, duree,
                capacite, date_limite, statut
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                titre = EXCLUDED.titre,
                description = EXCLUDED.description,
                date_debut = EXCLUDED.date_debut,
                duree = EXCLUDED.duree,
                capacite = EXCLUDED.capacite,
                date_limite = EXCLUDED.date_limite,
                statut = EXCLUDED.statut
            """.trimIndent(),
            randonnee.id,
            randonnee.titre,
            randonnee.description,
            randonnee.sentierId,
            randonnee.organisateurId,
            randonnee.dateDebut.toOffsetDateTime(),
            randonnee.duree,
            randonnee.capacite,
            randonnee.dateLimite.toOffsetDateTime(),
            randonnee.statut.name
        )

        randonnee.changementsStatut.forEach { changement ->
            jdbc.update(
                """
                INSERT INTO randonnee_changements (
                    id, randonnee_id, ancien_statut,
                    nouveau_statut, date_heure, auteur_id, motif
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (id) DO NOTHING
                """.trimIndent(),
                changement.id,
                randonnee.id,
                changement.ancienStatut?.name,
                changement.nouveauStatut.name,
                changement.dateHeure.toOffsetDateTime(),
                changement.auteurId,
                changement.motif
            )
        }
    }
}
