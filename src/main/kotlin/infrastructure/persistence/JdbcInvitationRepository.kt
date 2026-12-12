package infrastructure.persistence

import domain.hikers.CodeInvitation
import domain.hikers.InvitationRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class JdbcInvitationRepository(
    private val jdbc: JdbcTemplate
) : InvitationRepository {

    override fun findByCode(code: String): CodeInvitation? {
        return jdbc.query(
            "SELECT code, utilise FROM invitations WHERE code = ? FOR UPDATE",
            { rs, _ ->
                CodeInvitation(
                    code = rs.getString("code"),
                    utiliseInitialement = rs.getBoolean("utilise")
                )
            },
            code
        ).firstOrNull()
    }

    @Transactional
    override fun save(code: CodeInvitation) {
        jdbc.update(
            """
            INSERT INTO invitations (code, utilise)
            VALUES (?, ?)
            ON CONFLICT (code) DO UPDATE
            SET utilise = invitations.utilise OR EXCLUDED.utilise
            """.trimIndent(),
            code.code,
            code.utilise
        )
    }
}
