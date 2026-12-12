package application.usecases.implementation

import application.dtos.queries.SignInDto
import application.dtos.responses.SignedInUser
import application.usecases.InvalidCredentialsException
import application.usecases.SignIn
import domain.authentication.AuthFacade
import java.util.Locale

class SignInImpl(
    private val auth: AuthFacade
) : SignIn {

    override fun signIn(request: SignInDto): SignedInUser {
        if (request.email.isBlank() || request.password.isBlank()) {
            throw InvalidCredentialsException()
        }

        val compte = auth.authentifier(
            request.email.trim().lowercase(Locale.ROOT),
            request.password
        ) ?: throw InvalidCredentialsException()

        return SignedInUser(
            accountId = compte.id.toString(),
            hikerId = compte.randonneurId.toString(),
            email = compte.courriel,
            roles = compte.roles.map { it.name }.toSet()
        )
    }
}
