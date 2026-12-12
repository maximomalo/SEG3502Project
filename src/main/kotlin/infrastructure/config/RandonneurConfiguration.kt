package infrastructure.config

import application.dtos.queries.RegisterHikerDto
import application.services.EventPublisher
import application.services.ServiceHachage
import application.usecases.RegisterHiker
import application.usecases.implementation.RegisterHikerImpl
import domain.authentication.AuthFacade
import domain.authentication.CompteRepository
import domain.hikers.InvitationRepository
import domain.hikers.RandonneurFacade
import domain.hikers.RandonneurFactory
import domain.hikers.RandonneurRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.ZoneId

@Configuration
class RandonneurConfiguration {

    @Bean
    fun applicationClock(): Clock {
        return Clock.system(ZoneId.of("America/Toronto"))
    }

    @Bean
    fun authFacade(
        comptes: CompteRepository,
        hachage: ServiceHachage
    ): AuthFacade {
        return AuthFacade(comptes, hachage)
    }

    @Bean
    fun randonneurFacade(
        randonneurs: RandonneurRepository,
        invitations: InvitationRepository,
        factory: RandonneurFactory,
        auth: AuthFacade,
        events: EventPublisher,
        clock: Clock
    ): RandonneurFacade {
        return RandonneurFacade(
            randonneurs,
            invitations,
            factory,
            auth,
            events,
            clock
        )
    }

    @Bean
    fun registerHiker(
        facade: RandonneurFacade,
        clock: Clock,
        transactionManager: PlatformTransactionManager
    ): RegisterHiker {
        val implementation = RegisterHikerImpl(facade, clock)
        val transaction = TransactionTemplate(transactionManager)

        return object : RegisterHiker {
            override fun registerHiker(request: RegisterHikerDto) {
                transaction.executeWithoutResult {
                    implementation.registerHiker(request)
                }
            }
        }
    }
}
