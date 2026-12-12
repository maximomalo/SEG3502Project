package infrastructure.persistence

import domain.reports.*
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.time.ZoneId

@Repository
class JdbcSourceStatistiques(private val jdbc: JdbcTemplate) : SourceStatistiques {
    private fun count(d: DemandeRapport, sql: String): Int {
        val zone = ZoneId.of("America/Toronto")
        return jdbc.queryForObject(sql, Int::class.javaObjectType, d.sentierId,
            d.dateDebut.atStartOfDay(zone).toOffsetDateTime(),
            d.dateFin.plusDays(1).atStartOfDay(zone).toOffsetDateTime()) ?: 0
    }
    override fun compterRandonnees(d: DemandeRapport) = count(d, """
        SELECT COUNT(*) FROM randonnees r
        WHERE r.sentier_id = ? AND r.date_debut >= ? AND r.date_debut < ?
    """.trimIndent())
    override fun compterConfirmations(d: DemandeRapport) = count(d, """
        SELECT COUNT(*) FROM inscriptions i JOIN randonnees r ON r.id = i.randonnee_id
        WHERE r.sentier_id = ? AND r.date_debut >= ? AND r.date_debut < ?
          AND r.statut <> 'ANNULEE' AND i.statut = 'CONFIRMEE'
    """.trimIndent())
    override fun compterAnnulations(d: DemandeRapport) = count(d, """
        SELECT COUNT(*) FROM randonnees r
        WHERE r.sentier_id = ? AND r.date_debut >= ? AND r.date_debut < ? AND r.statut = 'ANNULEE'
    """.trimIndent())
}
