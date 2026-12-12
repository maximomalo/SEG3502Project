package infrastructure.persistence

import domain.notifications.*
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.UUID

@Repository
@Transactional(readOnly = true)
class JdbcNotificationRepository(
    private val jdbc: JdbcTemplate,
    private val clock: Clock
) : NotificationRepository {

    override fun findPending(): List<Notification> {
        return jdbc.query(
            """
            SELECT * FROM notifications
            WHERE statut IN ('EN_ATTENTE', 'ECHEC')
            ORDER BY date_creation, id
            """.trimIndent(),
            { rs, _ ->
                val id = rs.getObject("id", UUID::class.java)
                val fuseau = ZoneId.of("America/Toronto")

                val tentatives = jdbc.query(
                    """
                    SELECT * FROM notification_tentatives
                    WHERE notification_id = ?
                    ORDER BY ordre
                    """.trimIndent(),
                    { resultat, _ ->
                        TentativeEnvoi(
                            id = resultat.getObject(
                                "id",
                                UUID::class.java
                            ),
                            dateHeure = resultat.getObject(
                                "date_heure",
                                OffsetDateTime::class.java
                            ).atZoneSameInstant(fuseau),
                            succes = resultat.getBoolean("succes"),
                            detailsErreur = resultat.getString(
                                "details_erreur"
                            )
                        )
                    },
                    id
                )

                Notification(
                    id = id,
                    destinataireId = rs.getObject(
                        "destinataire_id",
                        UUID::class.java
                    ),
                    randonneeId = rs.getObject(
                        "randonnee_id",
                        UUID::class.java
                    ),
                    type = TypeNotification.valueOf(
                        rs.getString("type")
                    ),
                    contenu = ContenuMessage(
                        objet = rs.getString("objet"),
                        corps = rs.getString("corps")
                    ),
                    dateCreation = rs.getObject(
                        "date_creation",
                        OffsetDateTime::class.java
                    ).atZoneSameInstant(fuseau),
                    clock = clock,
                    statutInitial = StatutEnvoi.valueOf(
                        rs.getString("statut")
                    ),
                    tentativesInitiales = tentatives
                )
            }
        )
    }

    @Transactional
    override fun save(notification: Notification) {
        jdbc.update(
            """
            INSERT INTO notifications (
                id, destinataire_id, randonnee_id,
                type, objet, corps, statut, date_creation
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                statut = EXCLUDED.statut
            """.trimIndent(),
            notification.id,
            notification.destinataireId,
            notification.randonneeId,
            notification.type.name,
            notification.contenu.objet,
            notification.contenu.corps,
            notification.statut.name,
            notification.dateCreation.toOffsetDateTime()
        )

        notification.tentatives.forEach { tentative ->
            jdbc.update(
                """
                INSERT INTO notification_tentatives (
                    id, notification_id,
                    date_heure, succes, details_erreur
                )
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (id) DO NOTHING
                """.trimIndent(),
                tentative.id,
                notification.id,
                tentative.dateHeure.toOffsetDateTime(),
                tentative.succes,
                tentative.detailsErreur
            )
        }
    }
}
