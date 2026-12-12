package application.usecases

import application.dtos.queries.SignInDto
import application.dtos.responses.SignedInUser

interface SignIn {
    fun signIn(request: SignInDto): SignedInUser
}

class InvalidCredentialsException :
    RuntimeException("Courriel ou mot de passe incorrect.")
