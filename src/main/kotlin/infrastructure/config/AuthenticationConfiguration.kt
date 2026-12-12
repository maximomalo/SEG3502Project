package infrastructure.config

import application.dtos.queries.SignInDto
import application.dtos.responses.SignedInUser
import application.usecases.SignIn
import application.usecases.implementation.SignInImpl
import domain.authentication.AuthFacade
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

@Configuration
class AuthenticationConfiguration {

    @Bean
    fun signIn(
        auth: AuthFacade,
        transactionManager: PlatformTransactionManager
    ): SignIn {
        val implementation = SignInImpl(auth)
        val transaction = TransactionTemplate(transactionManager)
        transaction.isReadOnly = true

        return object : SignIn {
            override fun signIn(request: SignInDto): SignedInUser {
                return requireNotNull(
                    transaction.execute {
                        implementation.signIn(request)
                    }
                )
            }
        }
    }
}
