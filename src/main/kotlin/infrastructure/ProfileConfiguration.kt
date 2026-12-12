package infrastructure

import application.usecases.GetHikerProfile
import application.usecases.HikerProfileResponse
import domain.hikers.RandonneurFacade
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

@Configuration
class ProfileConfiguration {
    @Bean
    fun getHikerProfile(
        randonneurs: RandonneurFacade,
        transactionManager: PlatformTransactionManager
    ): GetHikerProfile {
        val transaction = TransactionTemplate(transactionManager)
        transaction.isReadOnly = true

        return object : GetHikerProfile {
            override fun execute(
                actorId: String,
                hikerId: String
            ): HikerProfileResponse {
                return checkNotNull(transaction.execute {
                    val profil = randonneurs.obtenirPourModification(
                        UUID.fromString(actorId),
                        UUID.fromString(hikerId)
                    )

                    HikerProfileResponse(
                        id = profil.id.toString(),
                        name = profil.nom,
                        email = profil.courriel.valeur,
                        skillLevel = profil.niveau.name,
                        membershipStatus = profil.adhesion.name
                    )
                })
            }
        }
    }
}
