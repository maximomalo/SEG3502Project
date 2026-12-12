package infrastructure.persistence

import application.dtos.queries.RegisterHikerDto
import application.services.ServiceHachage
import application.usecases.RegisterHiker
import domain.authentication.CompteRepository
import domain.hikers.CodeInvitation
import domain.hikers.Courriel
import domain.hikers.InvitationRepository
import domain.hikers.RandonneurRepository
import domain.hikers.StatutAdhesion
import infrastructure.CairnApplication
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.junit4.SpringRunner
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.LocalDate
import java.util.UUID

@RunWith(SpringRunner::class)
@SpringBootTest(
    classes = [CairnApplication::class],
    webEnvironment = SpringBootTest.WebEnvironment.NONE
)
class RegistrationIntegrationTest {

    @Autowired
    private lateinit var registerHiker: RegisterHiker

    @Autowired
    private lateinit var randonneurs: RandonneurRepository

    @Autowired
    private lateinit var comptes: CompteRepository

    @Autowired
    private lateinit var invitations: InvitationRepository

    @Autowired
    private lateinit var hachage: ServiceHachage

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @Autowired
    private lateinit var transactionManager: PlatformTransactionManager

    private val courrielsTest = mutableListOf<String>()
    private val invitationsTest = mutableListOf<String>()

    private fun preparerDemande(
        prenom: String = "Membre"
    ): RegisterHikerDto {
        val email = "${UUID.randomUUID()}@example.com"
        val code = "INV-${UUID.randomUUID()}"

        courrielsTest.add(email)
        invitationsTest.add(code)

        invitations.save(CodeInvitation(code))

        return RegisterHikerDto(
            invitationCode = code,
            email = email,
            password = "MotDePasseTest123!",
            firstName = prenom,
            lastName = "Integration",
            birthDate = LocalDate.of(1990, 1, 1),
            skillLevel = "intermédiaire",
            waiverAccepted = true,
            emergencyContactName = "Contact Test",
            emergencyContactPhone = "6135550100",
            emergencyContactRelationship = "Parent"
        )
    }

    @Test
    fun creerCompteAvecProfilEtMotDePasseHache() {
        val demande = preparerDemande()

        registerHiker.registerHiker(demande)

        val membre = requireNotNull(
            randonneurs.findByCourriel(Courriel(demande.email))
        )
        val compte = requireNotNull(
            comptes.findByCourriel(demande.email)
        )

        assertEquals(membre.id, compte.randonneurId)
        assertEquals(StatutAdhesion.ACTIVE, membre.adhesion)
        assertEquals("Membre Integration", membre.nom)

        assertNotEquals(demande.password, compte.motDePasseHash)

        assertTrue(
            hachage.verifier(
                demande.password,
                compte.motDePasseHash
            )
        )
        assertFalse(
            hachage.verifier(
                "MauvaisMotDePasse",
                compte.motDePasseHash
            )
        )

        assertTrue(
            requireNotNull(
                invitations.findByCode(demande.invitationCode)
            ).utilise
        )
    }

    @Test
    fun annulerTouteLaCreationSiLaSauvegardeDuProfilEchoue() {
        val demande = preparerDemande(
            prenom = "X".repeat(201)
        )

        assertThrows(DataIntegrityViolationException::class.java) {
            registerHiker.registerHiker(demande)
        }

        assertNull(
            randonneurs.findByCourriel(Courriel(demande.email))
        )
        assertNull(comptes.findByCourriel(demande.email))

        assertFalse(
            requireNotNull(
                invitations.findByCode(demande.invitationCode)
            ).utilise
        )
    }

    @After
    fun nettoyerDonneesTest() {
        TransactionTemplate(transactionManager).executeWithoutResult {
            courrielsTest.forEach { email ->
                jdbc.update(
                    """
                    DELETE FROM compte_roles
                    WHERE compte_id IN (
                        SELECT id FROM comptes
                        WHERE LOWER(courriel) = LOWER(?)
                    )
                    """.trimIndent(),
                    email
                )

                jdbc.update(
                    "DELETE FROM comptes WHERE LOWER(courriel) = LOWER(?)",
                    email
                )

                jdbc.update(
                    """
                    DELETE FROM certifications
                    WHERE randonneur_id IN (
                        SELECT id FROM randonneurs
                        WHERE LOWER(courriel) = LOWER(?)
                    )
                    """.trimIndent(),
                    email
                )

                jdbc.update(
                    "DELETE FROM randonneurs WHERE LOWER(courriel) = LOWER(?)",
                    email
                )
            }

            invitationsTest.forEach { code ->
                jdbc.update(
                    "DELETE FROM invitations WHERE code = ?",
                    code
                )
            }
        }
    }
}
