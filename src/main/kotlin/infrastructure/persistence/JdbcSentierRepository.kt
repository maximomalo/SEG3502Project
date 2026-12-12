package infrastructure.persistence

import domain.trails.*
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.UUID

@Repository
class JdbcSentierRepository(
    private val jdbc: JdbcTemplate
) : SentierRepository {

    @Transactional(readOnly = true)
    override fun findById(id: UUID): Sentier? {
        return jdbc.query(
            "SELECT * FROM sentiers WHERE id = ?",
            { rs, _ ->
                val saisons = jdbc.query(
                    "SELECT saison FROM sentier_saisons WHERE sentier_id = ?",
                    { resultat, _ ->
                        Saison.valueOf(resultat.getString("saison"))
                    },
                    id
                ).toSet()

                val periodes = jdbc.query(
                    """
                    SELECT debut, fin
                    FROM sentier_periodes
                    WHERE sentier_id = ?
                    ORDER BY debut, fin
                    """.trimIndent(),
                    { resultat, _ ->
                        PeriodeOuverture(
                            debut = resultat.getObject(
                                "debut",
                                LocalDate::class.java
                            ),
                            fin = resultat.getObject(
                                "fin",
                                LocalDate::class.java
                            )
                        )
                    },
                    id
                )

                Sentier(
                    id = rs.getObject("id", UUID::class.java),
                    identifiantCCN = rs.getString("identifiant_ccn"),
                    nom = rs.getString("nom"),
                    difficulte = Difficulte.valueOf(
                        rs.getString("difficulte")
                    ),
                    randonneePermise = rs.getBoolean("randonnee_permise"),
                    saisonsOuverture = saisons,
                    derniereActualisation = rs.getObject(
                        "derniere_actualisation",
                        OffsetDateTime::class.java
                    ).atZoneSameInstant(
                        ZoneId.of("America/Toronto")
                    ),
                    pointDepart = PointDepart(
                        nom = rs.getString("point_nom"),
                        latitude = rs.getDouble("point_latitude"),
                        longitude = rs.getDouble("point_longitude")
                    ),
                    periodesOuverture = periodes
                )
            },
            id
        ).firstOrNull()
    }

    @Transactional
    override fun save(sentier: Sentier) {
        jdbc.update(
            """
            INSERT INTO sentiers (
                id, identifiant_ccn, nom, difficulte,
                randonnee_permise, derniere_actualisation,
                point_nom, point_latitude, point_longitude
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                identifiant_ccn = EXCLUDED.identifiant_ccn,
                nom = EXCLUDED.nom,
                difficulte = EXCLUDED.difficulte,
                randonnee_permise = EXCLUDED.randonnee_permise,
                derniere_actualisation = EXCLUDED.derniere_actualisation,
                point_nom = EXCLUDED.point_nom,
                point_latitude = EXCLUDED.point_latitude,
                point_longitude = EXCLUDED.point_longitude
            """.trimIndent(),
            sentier.id,
            sentier.identifiantCCN,
            sentier.nom,
            sentier.difficulte.name,
            sentier.randonneePermise,
            sentier.derniereActualisation.toOffsetDateTime(),
            sentier.pointDepart.nom,
            sentier.pointDepart.latitude,
            sentier.pointDepart.longitude
        )

        jdbc.update(
            "DELETE FROM sentier_saisons WHERE sentier_id = ?",
            sentier.id
        )

        sentier.saisonsOuverture.forEach { saison ->
            jdbc.update(
                "INSERT INTO sentier_saisons (sentier_id, saison) VALUES (?, ?)",
                sentier.id,
                saison.name
            )
        }

        jdbc.update(
            "DELETE FROM sentier_periodes WHERE sentier_id = ?",
            sentier.id
        )

        sentier.periodesOuverture.forEach { periode ->
            jdbc.update(
                """
                INSERT INTO sentier_periodes (sentier_id, debut, fin)
                VALUES (?, ?, ?)
                """.trimIndent(),
                sentier.id,
                periode.debut,
                periode.fin
            )
        }
    }

    @Transactional(readOnly = true)
    override fun findAll(): List<Sentier> {
        val ids = jdbc.query(
            "SELECT id FROM sentiers ORDER BY nom, id",
            { rs, _ -> rs.getObject("id", UUID::class.java) }
        )

        return ids.mapNotNull { findById(it) }
    }
}
