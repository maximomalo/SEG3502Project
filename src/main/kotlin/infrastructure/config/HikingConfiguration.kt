package infrastructure.config

import application.dtos.queries.*
import application.services.*
import application.usecases.*
import application.usecases.implementation.*
import domain.authentication.AuthFacade
import domain.hikers.RandonneurFacade
import domain.hikers.RandonneurRepository
import domain.hikes.*
import domain.notifications.*
import domain.registrations.*
import domain.trails.*
import org.springframework.beans.factory.ObjectProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock

@Configuration
class HikingConfiguration(
    transactionManager: PlatformTransactionManager
) {
    private val writeTransaction = TransactionTemplate(transactionManager)

    private val readTransaction = TransactionTemplate(
        transactionManager
    ).apply {
        isReadOnly = true
    }

    private fun write(action: () -> Unit) {
        writeTransaction.executeWithoutResult {
            action()
        }
    }

    private fun <T : Any> read(action: () -> T): T {
        return requireNotNull(
            readTransaction.execute {
                action()
            }
        )
    }

    @Bean
    fun sentierFacade(
        repository: SentierRepository,
        source: SourceSentiersCCN,
        events: EventPublisher
    ): SentierFacade {
        return SentierFacade(repository, source, events)
    }

    @Bean
    fun randonneeFacade(
        repository: RandonneeRepository,
        factory: RandonneeFactory,
        randonneurs: RandonneurFacade,
        sentiers: SentierFacade,
        auth: AuthFacade,
        notifications: NotificationFacade,
        inscriptions: ObjectProvider<InscriptionFacade>,
        inscriptionsRepository: InscriptionRepository,
        events: EventPublisher,
        clock: Clock
    ): RandonneeFacade {
        return RandonneeFacade(
            repository = repository,
            eventPublisher = events,
            clock = clock,
            factory = factory,
            randonneurs = randonneurs,
            sentiers = sentiers,
            auth = auth,
            annulerInscriptions = { id ->
                inscriptions.getObject().annulerPourRandonnee(id)
            },
            notifications = notifications,
            inscriptionsLecture = inscriptionsRepository
        )
    }

    @Bean
    fun notificationFacade(
        repository: NotificationRepository,
        factory: NotificationFactory,
        courriel: ServiceCourriel,
        inscriptionsRepository: InscriptionRepository,
        randonneurs: RandonneurRepository,
        events: EventPublisher,
        randonnees: ObjectProvider<RandonneeFacade>,
        inscriptions: ObjectProvider<InscriptionFacade>,
        sentiers: SentierFacade,
        meteo: ServiceMeteo
    ): NotificationFacade {
        return NotificationFacade(
            repository = repository,
            factory = factory,
            serviceCourriel = courriel,
            inscriptions = inscriptionsRepository,
            randonneurs = randonneurs,
            eventPublisher = events,
            fournirRandonneesRappels = { randonnees.getObject() },
            confirmesRappels = { id ->
                inscriptions.getObject().trouverConfirmes(id)
            },
            sentiersRappels = sentiers,
            serviceMeteo = meteo
        )
    }

    @Bean
    fun inscriptionFacade(
        repository: InscriptionRepository,
        factory: InscriptionFactory,
        randonneurs: RandonneurFacade,
        randonnees: RandonneeFacade,
        sentiers: SentierFacade,
        notifications: NotificationFacade,
        events: EventPublisher,
        clock: Clock
    ): InscriptionFacade {
        return InscriptionFacade(
            repository,
            factory,
            randonneurs,
            randonnees,
            sentiers,
            notifications,
            events,
            clock
        )
    }

    @Bean
    fun browseHikes(facade: RandonneeFacade): BrowseHikes {
        val implementation = BrowseHikesImpl(facade)

        return object : BrowseHikes {
            override fun browseHikes(request: BrowseHikesDto) =
                read { implementation.browseHikes(request) }

            override fun viewHikeDetails(request: ViewHikeDetailsDto) =
                read { implementation.viewHikeDetails(request) }
        }
    }

    @Bean
    fun createHike(facade: RandonneeFacade): CreateHike {
        val implementation = CreateHikeImpl(facade)

        return object : CreateHike {
            override fun createHike(request: CreateHikeDto) =
                write { implementation.createHike(request) }
        }
    }

    @Bean
    fun registerForHike(facade: InscriptionFacade): RegisterForHike {
        val implementation = RegisterForHikeImpl(facade)

        return object : RegisterForHike {
            override fun registerForHike(request: RegisterForHikeDto) =
                write { implementation.registerForHike(request) }
        }
    }

    @Bean
    fun cancelRegistration(
        facade: InscriptionFacade
    ): CancelRegistration {
        val implementation = CancelRegistrationImpl(facade)

        return object : CancelRegistration {
            override fun cancelRegistration(request: CancelRegistrationDto) =
                write { implementation.cancelRegistration(request) }
        }
    }

    @Bean
    fun closeHike(facade: RandonneeFacade): CloseHike {
        val implementation = CloseHikeImpl(facade)

        return object : CloseHike {
            override fun closeHike(request: CloseHikeDto) =
                write { implementation.closeHike(request) }
        }
    }

    @Bean
    fun cancelHike(facade: RandonneeFacade): CancelHike {
        val implementation = CancelHikeImpl(facade)

        return object : CancelHike {
            override fun cancelHike(request: CancelHikeDto) =
                write { implementation.cancelHike(request) }
        }
    }

    @Bean
    fun sendHikeReminder(
        facade: NotificationFacade
    ): SendHikeReminder {
        val implementation = SendHikeReminderImpl(facade)

        return object : SendHikeReminder {
            override fun sendHikeReminders(request: SendHikeReminderDto) =
                write { implementation.sendHikeReminders(request) }
        }
    }

    @Bean
    fun updateHiker(facade: RandonneurFacade): UpdateHiker {
        val implementation = UpdateHikerImpl(facade)

        return object : UpdateHiker {
            override fun updateProfile(request: UpdateHikerProfileDto) =
                write { implementation.updateProfile(request) }

            override fun updateMembership(request: UpdateMembershipDto) =
                write { implementation.updateMembership(request) }

            override fun addOrganizerCertification(
                request: AddOrganizerCertificationDto
            ) = write {
                implementation.addOrganizerCertification(request)
            }
        }
    }

    @Bean
    fun publicBrowseHikes(
        browseHikes: BrowseHikes
    ): PublicBrowseHikes {
        return PublicBrowseHikes(browseHikes)
    }

    @Bean
    fun getTrailCatalog(
        sentiers: SentierFacade
    ): GetTrailCatalog {
        return GetTrailCatalog(sentiers)
    }
}
