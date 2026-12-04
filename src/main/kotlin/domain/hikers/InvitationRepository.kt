package domain.hikers

interface InvitationRepository {
    fun findByCode(code: String): CodeInvitation?

    fun save(code: CodeInvitation)
}
