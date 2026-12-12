package infrastructure.bootstrap

import application.dtos.queries.CreateHikeDto
import application.dtos.queries.RegisterHikerDto
import application.usecases.CreateHike
import application.usecases.RegisterHiker
import domain.authentication.CompteRepository
import domain.authentication.Role
import domain.hikers.*
import domain.hikes.CriteresRecherche
import domain.hikes.RandonneeRepository
import domain.trails.SentierFacade
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

@Component
@Profile("dev")
class DemoDataInitializer(
    private val registerHiker: RegisterHiker,
    private val createHike: CreateHike,
    private val comptes: CompteRepository,
    private val membres: RandonneurRepository,
    private val invitations: InvitationRepository,
    private val sentiers: SentierFacade,
    private val randonnees: RandonneeRepository,
    private val clock: Clock,
    transactionManager: PlatformTransactionManager
) : ApplicationRunner {
    private val transaction = TransactionTemplate(transactionManager)

    override fun run(args: ApplicationArguments) {
        transaction.executeWithoutResult {
            sentiers.synchroniserCCN()

            creerCompte(
                "admin@cairn.local",
                "Administrateur",
                Role.ADMINISTRATEUR
            )

            val organisateur = creerCompte(
                "organisateur@cairn.local",
                "Organisateur",
                Role.ORGANISATEUR
            )

            creerCompte(
                "randonneur@cairn.local",
                "Randonneur",
                Role.RANDONNEUR
            )

            listOf(
                "CAIRN-INVITATION-001",
                "CAIRN-INVITATION-002",
                "CAIRN-INVITATION-003"
            ).forEach {
                invitations.save(CodeInvitation(it))
            }

            val debut = ZonedDateTime.now(clock)
                .plusDays(7)
                .withHour(9)
                .withMinute(0)
                .withSecond(0)
                .withNano(0)

            val sentier = sentiers.lister().firstOrNull {
                it.estAccessible(debut.toLocalDate())
            }

            val existe = randonnees.findVisibles(
                CriteresRecherche()
            ).any {
                it.organisateurId == organisateur.id &&
                    it.titre == "Randonnée de démonstration"
            }

            if (sentier != null && !existe) {
                createHike.createHike(
                    CreateHikeDto(
                        organizerId = organisateur.id.toString(),
                        trailId = sentier.id.toString(),
                        title = "Randonnée de démonstration",
                        description = "Sortie de démonstration du club Cairn.",
                        startDateTime = debut,
                        durationMinutes = 60,
                        capacity = 5,
                        registrationDeadline = debut.minusDays(1)
                    )
                )
            }
        }
    }

    private fun creerCompte(
        email: String,
        prenom: String,
        role: Role
    ): Randonneur {
        if (comptes.findByCourriel(email) == null) {
            val code = "INITIALISATION-${UUID.randomUUID()}"
            invitations.save(CodeInvitation(code))

            registerHiker.registerHiker(
                RegisterHikerDto(
                    invitationCode = code,
                    email = email,
                    password = "CairnDemo123!",
                    firstName = prenom,
                    lastName = "Demo",
                    birthDate = LocalDate.of(1990, 1, 1),
                    skillLevel = "expert",
                    waiverAccepted = true,
                    emergencyContactName = "Contact Demo",
                    emergencyContactPhone = "6135550100",
                    emergencyContactRelationship = "Parent"
                )
            )
        }

        val compte = requireNotNull(comptes.findByCourriel(email))
        val membre = requireNotNull(
            membres.findById(compte.randonneurId)
        )

        compte.ajouterRole(role)
        comptes.save(compte)

        if (
            role == Role.ORGANISATEUR &&
            membre.certifications.none { it.numero == "DEMO-ORG" }
        ) {
            membre.ajouterCertification(
                Certification(
                    id = UUID.randomUUID(),
                    numero = "DEMO-ORG",
                    dateDelivrance = LocalDate.now(clock).minusYears(1),
                    dateExpiration = LocalDate.now(clock).plusYears(2),
                    niveauOrganisateur = NiveauHabilete.EXPERT
                )
            )
            membres.save(membre)
        }

        return membre
    }
}
