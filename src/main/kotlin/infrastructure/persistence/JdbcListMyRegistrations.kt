package infrastructure.persistence

import application.usecases.ListMyRegistrations
import application.usecases.MyRegistrationResponse
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.UUID

@Repository
class JdbcListMyRegistrations(
    private val jdbc: JdbcTemplate
) : ListMyRegistrations {

    @Transactional(readOnly = true)
    override fun execute(hikerId: String): List<MyRegistrationResponse> {
        val zone = ZoneId.of("America/Toronto")

        return jdbc.query(
            """
            SELECT
                i.id,
                i.randonnee_id,
                i.statut AS inscription_statut,
                i.position_attente,
                r.titre,
                r.date_debut,
                r.date_limite,
                r.statut AS randonnee_statut
            FROM inscriptions i
            JOIN randonnees r ON r.id = i.randonnee_id
            WHERE i.randonneur_id = ?
            ORDER BY r.date_debut DESC, i.date_demande DESC, i.id
            """.trimIndent(),
            { rs, _ ->
                val position = rs.getInt("position_attente")
                val positionNullable = if (rs.wasNull()) null else position

                MyRegistrationResponse(
                    id = rs.getObject("id", UUID::class.java).toString(),
                    hikeId = rs.getObject(
                        "randonnee_id", UUID::class.java
                    ).toString(),
                    hikeTitle = rs.getString("titre"),
                    hikeStart = rs.getObject(
                        "date_debut", OffsetDateTime::class.java
                    ).atZoneSameInstant(zone),
                    hikeStatus = rs.getString("randonnee_statut"),
                    registrationDeadline = rs.getObject(
                        "date_limite", OffsetDateTime::class.java
                    ).atZoneSameInstant(zone),
                    status = rs.getString("inscription_statut"),
                    waitingPosition = positionNullable
                )
            },
            UUID.fromString(hikerId)
        )
    }
}
