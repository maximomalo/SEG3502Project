package domain.hikers

import java.util.UUID

data class RandonneurCree(
    val randonneurId: UUID
)

data class CodeInvitationUtilise(
    val code: String,
    val randonneurId: UUID
)
