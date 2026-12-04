package stubs

import domain.hikers.CodeInvitation
import domain.hikers.InvitationRepository

class InvitationRepositoryStub : InvitationRepository {
    private val invitations = mutableMapOf<String, CodeInvitation>()

    override fun findByCode(code: String): CodeInvitation? {
        return invitations[code]
    }

    override fun save(code: CodeInvitation) {
        invitations[code.code] = code
    }
}
