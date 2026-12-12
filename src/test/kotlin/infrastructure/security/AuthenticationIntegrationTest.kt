package infrastructure.security

import application.dtos.queries.RegisterHikerDto
import application.dtos.queries.SignInDto
import application.usecases.RegisterHiker
import com.fasterxml.jackson.databind.ObjectMapper
import domain.hikers.CodeInvitation
import domain.hikers.InvitationRepository
import infrastructure.CairnApplication
import jakarta.servlet.http.Cookie
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockCookie
import org.springframework.mock.web.MockHttpSession
import org.springframework.test.context.junit4.SpringRunner
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.LocalDate
import java.util.UUID

@RunWith(SpringRunner::class)
@SpringBootTest(classes = [CairnApplication::class])
@AutoConfigureMockMvc
class AuthenticationIntegrationTest {

    @Autowired
    private lateinit var mvc: MockMvc

    @Autowired
    private lateinit var mapper: ObjectMapper

    @Autowired
    private lateinit var registerHiker: RegisterHiker

    @Autowired
    private lateinit var invitations: InvitationRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @Autowired
    private lateinit var transactionManager: PlatformTransactionManager

    private val email = "${UUID.randomUUID()}@example.com"
    private val code = "INV-${UUID.randomUUID()}"
    private val password = "MotDePasseTest123!"

    @Before
    fun creerCompteTest() {
        invitations.save(CodeInvitation(code))

        registerHiker.registerHiker(
            RegisterHikerDto(
                invitationCode = code,
                email = email,
                password = password,
                firstName = "Membre",
                lastName = "Test",
                birthDate = LocalDate.of(1990, 1, 1),
                skillLevel = "intermédiaire",
                waiverAccepted = true,
                emergencyContactName = "Contact",
                emergencyContactPhone = "6135550100",
                emergencyContactRelationship = "Parent"
            )
        )
    }

    private fun obtenirCsrf(
        session: MockHttpSession
    ): Pair<String, Cookie> {
        val response = mvc.perform(
            get("/api/auth/csrf").session(session)
        )
            .andExpect(status().isOk())
            .andReturn()
            .response

        val json = mapper.readTree(response.contentAsString)
        val token = json.get("token").asText()

        assertTrue(token.isNotBlank())
        assertEquals(
            "X-XSRF-TOKEN",
            json.get("headerName").asText()
        )

        val cookieHeader = response.getHeaders("Set-Cookie")
            .first { it.startsWith("XSRF-TOKEN=") }

        val cookie = MockCookie.parse(cookieHeader)
        assertEquals(token, cookie.value)

        return token to cookie
    }

    private fun connexion(
        session: MockHttpSession,
        motDePasse: String
    ): MvcResult {
        val csrf = obtenirCsrf(session)

        return mvc.perform(
            post("/api/auth/login")
                .session(session)
                .cookie(csrf.second)
                .header("X-XSRF-TOKEN", csrf.first)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    mapper.writeValueAsString(
                        SignInDto(email, motDePasse)
                    )
                )
        ).andReturn()
    }

    @Test
    fun connexionSessionEtDeconnexion() {
        mvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized())

        val sessionInitiale = MockHttpSession()
        val ancienId = sessionInitiale.id

        val login = connexion(sessionInitiale, password)

        assertEquals(200, login.response.status)

        val utilisateur = mapper.readTree(
            login.response.contentAsString
        )

        assertEquals(email, utilisateur.get("email").asText())
        assertTrue(utilisateur.get("roles").toString().contains("RANDONNEUR"))
        assertFalse(utilisateur.has("password"))
        assertFalse(utilisateur.has("motDePasseHash"))
        assertFalse(login.response.contentAsString.contains(password))

        val session = login.request.getSession(false) as MockHttpSession

        assertNotEquals(ancienId, session.id)

        val me = mvc.perform(
            get("/api/auth/me").session(session)
        )
            .andExpect(status().isOk())
            .andReturn()

        val utilisateurConnecte = mapper.readTree(
            me.response.contentAsString
        )

        assertEquals(
            utilisateur.get("accountId").asText(),
            utilisateurConnecte.get("accountId").asText()
        )
        assertEquals(
            utilisateur.get("hikerId").asText(),
            utilisateurConnecte.get("hikerId").asText()
        )

        val csrf = obtenirCsrf(session)

        mvc.perform(
            post("/api/auth/logout")
                .session(session)
                .cookie(csrf.second)
                .header("X-XSRF-TOKEN", csrf.first)
        ).andExpect(status().isNoContent())

        assertTrue(session.isInvalid)

        mvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized())
    }

    @Test
    fun refuserUnMauvaisMotDePasse() {
        val session = MockHttpSession()

        val resultat = connexion(
            session,
            "MauvaisMotDePasse"
        )

        assertEquals(401, resultat.response.status)

        mvc.perform(
            get("/api/auth/me").session(session)
        ).andExpect(status().isUnauthorized())
    }

    @Test
    fun refuserUneConnexionSansJetonCsrf() {
        mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    mapper.writeValueAsString(
                        SignInDto(email, password)
                    )
                )
        ).andExpect(status().isForbidden())
    }

    @After
    fun nettoyerDonneesTest() {
        TransactionTemplate(transactionManager).executeWithoutResult {
            jdbc.update(
                """
                DELETE FROM compte_roles
                WHERE compte_id IN (
                    SELECT id FROM comptes WHERE courriel = ?
                )
                """.trimIndent(),
                email
            )

            jdbc.update(
                "DELETE FROM comptes WHERE courriel = ?",
                email
            )

            jdbc.update(
                """
                DELETE FROM certifications
                WHERE randonneur_id IN (
                    SELECT id FROM randonneurs WHERE courriel = ?
                )
                """.trimIndent(),
                email
            )

            jdbc.update(
                "DELETE FROM randonneurs WHERE courriel = ?",
                email
            )

            jdbc.update(
                "DELETE FROM invitations WHERE code = ?",
                code
            )
        }
    }
}
