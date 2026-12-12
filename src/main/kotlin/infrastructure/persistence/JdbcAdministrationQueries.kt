package infrastructure.persistence

import application.usecases.*
import domain.authentication.AuthFacade
import domain.authentication.CompteRepository
import domain.authentication.Role
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.UUID

@Repository
class JdbcListAdminHikers(private val jdbc: JdbcTemplate) : ListAdminHikers {
    @Transactional(readOnly = true)
    override fun execute(): List<AdminHikerSummary> = jdbc.query(
        "SELECT id, nom, courriel, niveau, adhesion FROM randonneurs ORDER BY nom, id",
        { rs, _ ->
            val id = rs.getObject("id", UUID::class.java)
            val certifications = jdbc.query(
                "SELECT * FROM certifications WHERE randonneur_id = ? ORDER BY date_expiration, id",
                { c, _ -> CertificationSummary(c.getString("numero"),
                    c.getDate("date_delivrance").toLocalDate(), c.getDate("date_expiration").toLocalDate(),
                    c.getString("niveau_organisateur")) }, id)
            AdminHikerSummary(id.toString(), rs.getString("nom"), rs.getString("courriel"),
                rs.getString("niveau"), rs.getString("adhesion"), certifications)
        })
}

@Repository
class JdbcListManagedHikes(private val jdbc: JdbcTemplate,
    private val comptes: CompteRepository, private val auth: AuthFacade) : ListManagedHikes {
    @Transactional(readOnly = true)
    override fun execute(actorId: String): List<ManagedHikeSummary> {
        val id = UUID.fromString(actorId)
        val compte = requireNotNull(comptes.findById(id)) { "Compte introuvable." }
        val admin = auth.autoriser(id, Role.ADMINISTRATEUR)
        require(admin || auth.autoriser(id, Role.ORGANISATEUR)) { "Accès réservé aux organisateurs." }
        val condition = if (admin) "" else " WHERE r.organisateur_id = ?"
        val args = if (admin) emptyArray<Any>() else arrayOf<Any>(compte.randonneurId)
        return jdbc.query("""
            SELECT r.id, r.titre, r.date_debut, r.date_limite, r.statut, s.nom
            FROM randonnees r JOIN sentiers s ON s.id = r.sentier_id
        """.trimIndent() + condition + " ORDER BY r.date_debut DESC, r.id", { rs, _ ->
            val zone = ZoneId.of("America/Toronto")
            ManagedHikeSummary(rs.getObject("id", UUID::class.java).toString(), rs.getString("titre"),
                rs.getObject("date_debut", OffsetDateTime::class.java).atZoneSameInstant(zone),
                rs.getObject("date_limite", OffsetDateTime::class.java).atZoneSameInstant(zone),
                rs.getString("statut"), rs.getString("nom"))
        }, *args)
    }
}

@Repository
class JdbcDueHikes(private val jdbc: JdbcTemplate, private val clock: java.time.Clock) : DueHikes {
    override fun findIds(): List<String> = jdbc.query(
        "SELECT id FROM randonnees WHERE statut IN ('OUVERTE','COMPLETE') AND date_limite <= ? ORDER BY id",
        { rs, _ -> rs.getObject("id", UUID::class.java).toString() },
        OffsetDateTime.now(clock))
}
