package application.dtos.responses

import java.io.Serializable

data class SignedInUser(
    val accountId: String,
    val hikerId: String,
    val email: String,
    val roles: Set<String>
) : Serializable
