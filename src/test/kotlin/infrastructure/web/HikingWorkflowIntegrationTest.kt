package infrastructure.web

import application.dtos.queries.RegisterHikerDto
import application.dtos.responses.SignedInUser
import application.usecases.*
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import domain.authentication.CompteRepository
import domain.authentication.Role
import domain.hikers.*
import domain.hikes.*
import domain.registrations.*
import domain.trails.*
import infrastructure.CairnApplication
import jakarta.servlet.http.Cookie
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockCookie
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.test.context.junit4.SpringRunner
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

@RunWith(SpringRunner::class)
@SpringBootTest(classes = [CairnApplication::class], properties = [
    "app.scheduling.enabled=false", "spring.mail.port=9",
    "app.meteo.url=http://127.0.0.1:9/forecast"
])
@AutoConfigureMockMvc
@Transactional
class HikingWorkflowIntegrationTest {
    @Autowired private lateinit var mvc: MockMvc
    @Autowired private lateinit var mapper: ObjectMapper
    @Autowired private lateinit var jdbc: JdbcTemplate
    @Autowired private lateinit var register: RegisterHiker
    @Autowired private lateinit var comptes: CompteRepository
    @Autowired private lateinit var membres: RandonneurRepository
    @Autowired private lateinit var invitations: InvitationRepository
    @Autowired private lateinit var sentiers: SentierRepository
    @Autowired private lateinit var hikes: RandonneeRepository
    @Autowired private lateinit var inscriptions: InscriptionRepository
    @Autowired private lateinit var clock: Clock

    private fun user(role: Role = Role.RANDONNEUR): SignedInUser {
        val key = UUID.randomUUID().toString()
        val email = "$key@example.com"
        invitations.save(CodeInvitation(key))
        register.registerHiker(RegisterHikerDto(key, email, "TestPassword123!", "Test", key,
            LocalDate.of(1990, 1, 1), "EXPERT", true, null, "Contact", "6135550100", "Parent"))
        val c = requireNotNull(comptes.findByCourriel(email))
        c.ajouterRole(role); comptes.save(c)
        if (role == Role.ORGANISATEUR) {
            val m = requireNotNull(membres.findById(c.randonneurId))
            m.ajouterCertification(Certification(UUID.randomUUID(), key, LocalDate.now(clock).minusDays(1),
                LocalDate.now(clock).plusYears(1), NiveauHabilete.EXPERT))
            membres.save(m)
        }
        return SignedInUser(c.id.toString(), c.randonneurId.toString(), email, c.roles.map { it.name }.toSet())
    }
    private fun session(u: SignedInUser): MockHttpSession {
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = UsernamePasswordAuthenticationToken.authenticated(u, null,
            u.roles.map { SimpleGrantedAuthority("ROLE_$it") })
        return MockHttpSession().apply { setAttribute("SPRING_SECURITY_CONTEXT", context) }
    }
    private fun call(method: String, path: String, user: SignedInUser, body: Any? = null): MvcResult {
        val session = session(user)
        val csrf = mvc.perform(get("/api/auth/csrf").session(session)).andReturn().response
        val token = mapper.readTree(csrf.contentAsString)["token"].asText()
        val cookie: Cookie = MockCookie.parse(csrf.getHeaders("Set-Cookie").first { it.startsWith("XSRF-TOKEN=") })
        val req = request(HttpMethod.valueOf(method), path).session(session)
            .cookie(cookie).header("X-XSRF-TOKEN", token)
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(body))
        return mvc.perform(req).andReturn()
    }
    private fun json(r: MvcResult): JsonNode = mapper.readTree(r.response.contentAsByteArray)
    private fun trail(): Sentier {
        val now = ZonedDateTime.now(clock)
        val t = Sentier(UUID.randomUUID(), "TEST-${UUID.randomUUID()}", "Sentier test", Difficulte.FACILE,
            true, Saison.entries.toSet(), now, PointDepart("Rendez-vous", 45.5, -75.8),
            listOf(PeriodeOuverture(now.toLocalDate().minusYears(1), now.toLocalDate().plusYears(1))))
        sentiers.save(t); return t
    }
    private fun hike(org: SignedInUser, t: Sentier = trail(), capacity: Int = 1): Randonnee {
        val start = ZonedDateTime.now(clock).plusDays(1).withHour(14).withMinute(0).withSecond(0).withNano(0)
        val h = Randonnee(UUID.randomUUID(), "Sortie test", "Description test", t.id,
            UUID.fromString(org.hikerId), start, 60, capacity, start.minusHours(1), clock = clock)
        h.enregistrerCreation(); hikes.save(h); return h
    }

    @Test
    fun inscriptionAttentePromotionEtConfidentialite() {
        val org = user(Role.ORGANISATEUR); val a = user(); val b = user()
        val h = hike(org)
        assertEquals(201, call("POST", "/api/hikes/${h.id}/registrations", a).response.status)
        assertEquals(201, call("POST", "/api/hikes/${h.id}/registrations", b).response.status)
        assertEquals(400, call("POST", "/api/hikes/${h.id}/registrations", a).response.status)
        val first = requireNotNull(inscriptions.findActive(h.id, UUID.fromString(a.hikerId)))
        val second = requireNotNull(inscriptions.findActive(h.id, UUID.fromString(b.hikerId)))
        assertEquals(StatutInscription.EN_ATTENTE, second.statut)
        assertEquals(1, second.positionAttente)
        assertEquals(400, call("DELETE", "/api/registrations/${first.id}", b).response.status)
        assertEquals(204, call("DELETE", "/api/registrations/${first.id}", a).response.status)
        assertEquals(StatutInscription.CONFIRMEE, inscriptions.findById(second.id)?.statut)
        assertNull(inscriptions.findById(second.id)?.positionAttente)
        assertEquals(1, inscriptions.countConfirmed(h.id))
        val mine = json(call("GET", "/api/my/registrations", b))
        assertEquals(1, mine.size()); assertEquals(second.id.toString(), mine[0]["id"].asText())
        val history = json(call("GET", "/api/my/registrations", a))
        assertEquals("ANNULEE", history[0]["status"].asText())
        assertTrue((jdbc.queryForObject("SELECT COUNT(*) FROM notifications WHERE randonnee_id = ? AND statut = 'ECHEC'",
            Int::class.javaObjectType, h.id) ?: 0) >= 3)
        val publicList = json(mvc.perform(get("/api/hikes")).andReturn())
        assertFalse(publicList.any { it["id"].asText() == h.id.toString() })
    }

    @Test
    fun profilAdministrationEtPermissions() {
        val admin = user(Role.ADMINISTRATEUR); val member = user()
        val denied = call("GET", "/api/admin/hikers", member)
        assertEquals(403, denied.response.status)
        assertEquals(403, call("POST", "/api/admin/tasks/close", member).response.status)
        assertEquals(401, mvc.perform(get("/api/my/registrations")).andReturn().response.status)
        assertEquals(403, call("POST", "/api/hikes", member, emptyMap<String, String>()).response.status)
        val email = "${UUID.randomUUID()}@example.com"
        assertEquals(204, call("PUT", "/api/profile", member, mapOf(
            "firstName" to "Nouveau", "lastName" to "Nom", "email" to email, "skillLevel" to "AVANCE"
        )).response.status)
        assertEquals(email, comptes.findById(UUID.fromString(member.accountId))?.courriel)
        assertEquals(email, json(call("GET", "/api/profile", member))["email"].asText())
        assertEquals(204, call("PUT", "/api/admin/hikers/${member.hikerId}/membership", admin,
            mapOf("membershipStatus" to "EXPIREE")).response.status)
        assertEquals(StatutAdhesion.EXPIREE, membres.findById(UUID.fromString(member.hikerId))?.adhesion)
        assertEquals(201, call("POST", "/api/admin/hikers/${member.hikerId}/certifications", admin, mapOf(
            "certificationNumber" to "CERT-TEST", "issueDate" to LocalDate.now(clock).minusDays(1).toString(),
            "expirationDate" to LocalDate.now(clock).plusYears(1).toString(), "organizerLevel" to "EXPERT"
        )).response.status)
        assertTrue(Role.ORGANISATEUR in requireNotNull(comptes.findById(UUID.fromString(member.accountId))).roles)
        val list = call("GET", "/api/admin/hikers", admin)
        assertEquals(200, list.response.status)
        assertFalse(list.response.contentAsString.contains("motDePasseHash"))
        assertFalse(list.response.contentAsString.contains("contact_telephone"))
    }

    @Test
    fun creationAnnulationEtRapportParSentier() {
        val admin = user(Role.ADMINISTRATEUR); val org = user(Role.ORGANISATEUR)
        val other = user(Role.ORGANISATEUR); val member = user(); val t = trail()
        val start = ZonedDateTime.now(clock).plusDays(2)
        val title = "Creation-${UUID.randomUUID()}"
        val request = mapOf("trailId" to t.id.toString(), "title" to title, "description" to "Description",
            "startDateTime" to start.toString(), "registrationDeadline" to start.minusHours(1).toString(),
            "capacity" to 1, "durationMinutes" to 60)
        val created = call("POST", "/api/hikes", org, request)
        assertEquals(created.response.contentAsString, 201, created.response.status)
        val id = jdbc.queryForObject("SELECT id FROM randonnees WHERE titre = ?", UUID::class.java, title)!!
        assertEquals(201, call("POST", "/api/hikes/$id/registrations", member).response.status)
        assertEquals(400, call("POST", "/api/hikes/$id/cancel", other, mapOf("reason" to "Test")).response.status)
        assertEquals(204, call("POST", "/api/hikes/$id/cancel", org, mapOf("reason" to "Mauvais temps")).response.status)
        assertEquals(StatutRandonnee.ANNULEE, hikes.findById(id)?.statut)
        assertEquals(0, inscriptions.countConfirmed(id))
        assertTrue(json(call("GET", "/api/managed/hikes", org)).any { it["id"].asText() == id.toString() })
        val query = "/api/admin/reports/trail-usage?trailId=${t.id}&start=${start.toLocalDate()}&end=${start.toLocalDate()}"
        assertEquals(403, call("GET", query, member).response.status)
        val report = json(call("GET", query, admin))
        assertEquals(1, report["nombreRandonnees"].asInt())
        assertEquals(1, report["nombreAnnulations"].asInt())
        assertEquals(0, report["nombreParticipants"].asInt())
    }

    @Test
    fun rappelsMalgrePannesEtFermetureIdempotente() {
        val admin = user(Role.ADMINISTRATEUR); val org = user(Role.ORGANISATEUR); val member = user()
        val h = hike(org)
        assertEquals(201, call("POST", "/api/hikes/${h.id}/registrations", member).response.status)
        val date = h.dateDebut.toLocalDate().minusDays(1)
        val result = call("POST", "/api/admin/tasks/reminders", admin, mapOf("executionDate" to date.toString()))
        assertEquals(result.response.contentAsString, 200, result.response.status)
        val body = jdbc.queryForObject("SELECT corps FROM notifications WHERE randonnee_id = ? AND type = 'RAPPEL'",
            String::class.java, h.id)!!
        assertTrue(body.contains("Rendez-vous")); assertFalse(body.contains("Avertissement"))
        jdbc.update("UPDATE randonnees SET date_limite = ? WHERE id = ?",
            ZonedDateTime.now(clock).minusMinutes(1).toOffsetDateTime(), h.id)
        assertEquals(200, call("POST", "/api/admin/tasks/close", admin).response.status)
        assertEquals(StatutRandonnee.FERMEE, hikes.findById(h.id)?.statut)
        val count = hikes.findById(h.id)!!.changementsStatut.size
        assertEquals(200, call("POST", "/api/admin/tasks/close", admin).response.status)
        assertEquals(count, hikes.findById(h.id)!!.changementsStatut.size)
        assertEquals(400, call("POST", "/api/hikes/${h.id}/registrations", member).response.status)
    }
}
