package infrastructure.persistence

import domain.hikers.*
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.UUID

@Repository
class JdbcRandonneurRepository(
    private val jdbc: JdbcTemplate
) : RandonneurRepository {

    @Transactional(readOnly = true)
    override fun findById(id: UUID): Randonneur? {
        return jdbc.query(
            "SELECT * FROM randonneurs WHERE id = ?",
            { rs, _ -> lireRandonneur(rs) },
            id
        ).firstOrNull()
    }

    @Transactional(readOnly = true)
    override fun findByCourriel(courriel: Courriel): Randonneur? {
        return jdbc.query(
            "SELECT * FROM randonneurs WHERE LOWER(courriel) = LOWER(?)",
            { rs, _ -> lireRandonneur(rs) },
            courriel.valeur
        ).firstOrNull()
    }

    private fun lireRandonneur(rs: ResultSet): Randonneur {
        val id = rs.getObject("id", UUID::class.java)

        val dateAcceptation = rs.getObject(
            "decharge_date",
            OffsetDateTime::class.java
        ).atZoneSameInstant(ZoneId.of("America/Toronto"))

        val randonneur = Randonneur(
            id = id,
            courrielInitial = Courriel(rs.getString("courriel")),
            nomInitial = rs.getString("nom"),
            dateNaissance = rs.getObject(
                "date_naissance",
                LocalDate::class.java
            ),
            niveauInitial = NiveauHabilete.valueOf(
                rs.getString("niveau")
            ),
            adhesionInitiale = StatutAdhesion.valueOf(
                rs.getString("adhesion")
            ),
            contactUrgenceInitial = ContactUrgence(
                nom = rs.getString("contact_nom"),
                telephone = rs.getString("contact_telephone"),
                lien = rs.getString("contact_lien")
            ),
            decharge = Decharge(
                dateAcceptation = dateAcceptation,
                nomTuteur = rs.getString("decharge_tuteur")
            )
        )

        val certifications = jdbc.query(
            """
            SELECT *
            FROM certifications
            WHERE randonneur_id = ?
            ORDER BY date_delivrance, id
            """.trimIndent(),
            { resultat, _ ->
                Certification(
                    id = resultat.getObject("id", UUID::class.java),
                    numero = resultat.getString("numero"),
                    dateDelivrance = resultat.getObject(
                        "date_delivrance",
                        LocalDate::class.java
                    ),
                    dateExpiration = resultat.getObject(
                        "date_expiration",
                        LocalDate::class.java
                    ),
                    niveauOrganisateur = NiveauHabilete.valueOf(
                        resultat.getString("niveau_organisateur")
                    )
                )
            },
            id
        )

        certifications.forEach {
            randonneur.ajouterCertification(it)
        }

        return randonneur
    }

    @Transactional
    override fun save(randonneur: Randonneur) {
        jdbc.update(
            """
            INSERT INTO randonneurs (
                id, courriel, nom, date_naissance,
                niveau, adhesion,
                contact_nom, contact_telephone, contact_lien,
                decharge_date, decharge_tuteur
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                courriel = EXCLUDED.courriel,
                nom = EXCLUDED.nom,
                date_naissance = EXCLUDED.date_naissance,
                niveau = EXCLUDED.niveau,
                adhesion = EXCLUDED.adhesion,
                contact_nom = EXCLUDED.contact_nom,
                contact_telephone = EXCLUDED.contact_telephone,
                contact_lien = EXCLUDED.contact_lien,
                decharge_date = EXCLUDED.decharge_date,
                decharge_tuteur = EXCLUDED.decharge_tuteur
            """.trimIndent(),
            randonneur.id,
            randonneur.courriel.valeur,
            randonneur.nom,
            randonneur.dateNaissance,
            randonneur.niveau.name,
            randonneur.adhesion.name,
            randonneur.contactUrgence.nom,
            randonneur.contactUrgence.telephone,
            randonneur.contactUrgence.lien,
            randonneur.decharge.dateAcceptation.toOffsetDateTime(),
            randonneur.decharge.nomTuteur
        )

        jdbc.update(
            "DELETE FROM certifications WHERE randonneur_id = ?",
            randonneur.id
        )

        randonneur.certifications.forEach { certification ->
            jdbc.update(
                """
                INSERT INTO certifications (
                    id, randonneur_id, numero,
                    date_delivrance, date_expiration,
                    niveau_organisateur
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                certification.id,
                randonneur.id,
                certification.numero,
                certification.dateDelivrance,
                certification.dateExpiration,
                certification.niveauOrganisateur.name
            )
        }
    }
}
