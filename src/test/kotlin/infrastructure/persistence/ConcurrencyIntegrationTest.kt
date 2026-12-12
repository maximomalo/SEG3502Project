package infrastructure.persistence

import application.dtos.queries.CancelRegistrationDto
import application.dtos.queries.RegisterForHikeDto
import application.dtos.queries.RegisterHikerDto
import application.usecases.CancelRegistration
import application.usecases.RegisterForHike
import application.usecases.RegisterHiker
import domain.authentication.CompteRepository
import domain.hikers.CodeInvitation
import domain.hikers.InvitationRepository
import domain.hikes.Randonnee
import domain.hikes.RandonneeRepository
import domain.registrations.InscriptionRepository
import domain.registrations.StatutInscription
import domain.trails.*
import infrastructure.CairnApplication
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.junit4.SpringRunner
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(SpringRunner::class)
@SpringBootTest(classes = [CairnApplication::class], webEnvironment = SpringBootTest.WebEnvironment.NONE,
    properties = ["app.scheduling.enabled=false", "spring.mail.port=9"])
class ConcurrencyIntegrationTest {
    @Autowired private lateinit var jdbc: JdbcTemplate
    @Autowired private lateinit var tm: PlatformTransactionManager
    @Autowired private lateinit var register: RegisterHiker
    @Autowired private lateinit var join: RegisterForHike
    @Autowired private lateinit var cancel: CancelRegistration
    @Autowired private lateinit var invitations: InvitationRepository
    @Autowired private lateinit var comptes: CompteRepository
    @Autowired private lateinit var trails: SentierRepository
    @Autowired private lateinit var hikes: RandonneeRepository
    @Autowired private lateinit var registrations: InscriptionRepository
    @Autowired private lateinit var clock: Clock

    @Test
    fun dernierePlaceEtDoubleAnnulationSontSerialisees() {
        val emails = (1..3).map { "${UUID.randomUUID()}@example.com" }
        val codes = emails.map { "TEST-$it" }
        val trailId = UUID.randomUUID()
        val hikeId = UUID.randomUUID()
        val tx = TransactionTemplate(tm)
        val pool = Executors.newFixedThreadPool(2)
        try {
            val members = checkNotNull(tx.execute {
                emails.mapIndexed { i, email ->
                    invitations.save(CodeInvitation(codes[i]))
                    register.registerHiker(RegisterHikerDto(codes[i], email, "TestPassword123!", "Concurrent", "Test",
                        LocalDate.of(1990, 1, 1), "EXPERT", true, null, "Contact", "6135550100", "Parent"))
                    requireNotNull(comptes.findByCourriel(email)).randonneurId
                }
            })
            tx.executeWithoutResult {
                val now = ZonedDateTime.now(clock)
                trails.save(Sentier(trailId, "TEST-$trailId", "Test concurrence", Difficulte.FACILE,
                    true, Saison.entries.toSet(), now, PointDepart("Départ", 45.5, -75.8),
                    listOf(PeriodeOuverture(now.toLocalDate(), now.toLocalDate().plusYears(1)))))
                val h = Randonnee(hikeId, "Test concurrence", "Test", trailId, members[0],
                    now.plusDays(2), 60, 1, now.plusDays(1), clock = clock)
                h.enregistrerCreation(); hikes.save(h)
            }
            val start = CountDownLatch(1)
            val futures = members.drop(1).map { id -> pool.submit(Callable {
                start.await()
                join.registerForHike(RegisterForHikeDto(id.toString(), hikeId.toString()))
            }) }
            start.countDown(); futures.forEach { it.get(30, TimeUnit.SECONDS) }
            assertEquals(1, registrations.countConfirmed(hikeId))
            assertEquals(1, registrations.findWaiting(hikeId).size)
            val confirmed = registrations.findConfirmed(hikeId).single()
            val waiting = registrations.findWaiting(hikeId).single()
            val cancelStart = CountDownLatch(1)
            val results = (1..2).map { pool.submit(Callable {
                cancelStart.await()
                try {
                    cancel.cancelRegistration(CancelRegistrationDto(confirmed.randonneurId.toString(), confirmed.id.toString()))
                    true
                } catch (expected: IllegalArgumentException) { false }
            }) }
            cancelStart.countDown()
            assertEquals(1, results.count { it.get(30, TimeUnit.SECONDS) })
            assertEquals(1, registrations.countConfirmed(hikeId))
            assertEquals(StatutInscription.CONFIRMEE, registrations.findById(waiting.id)?.statut)
        } finally {
            pool.shutdownNow()
            pool.awaitTermination(30, TimeUnit.SECONDS)
            tx.executeWithoutResult {
                jdbc.update("DELETE FROM notification_tentatives WHERE notification_id IN (SELECT id FROM notifications WHERE randonnee_id = ?)", hikeId)
                jdbc.update("DELETE FROM notifications WHERE randonnee_id = ?", hikeId)
                jdbc.update("DELETE FROM inscription_changements WHERE inscription_id IN (SELECT id FROM inscriptions WHERE randonnee_id = ?)", hikeId)
                jdbc.update("DELETE FROM inscriptions WHERE randonnee_id = ?", hikeId)
                jdbc.update("DELETE FROM randonnee_changements WHERE randonnee_id = ?", hikeId)
                jdbc.update("DELETE FROM randonnees WHERE id = ?", hikeId)
                jdbc.update("DELETE FROM sentier_saisons WHERE sentier_id = ?", trailId)
                jdbc.update("DELETE FROM sentier_periodes WHERE sentier_id = ?", trailId)
                jdbc.update("DELETE FROM sentiers WHERE id = ?", trailId)
                emails.forEach { email ->
                    jdbc.update("DELETE FROM compte_roles WHERE compte_id IN (SELECT id FROM comptes WHERE courriel = ?)", email)
                    jdbc.update("DELETE FROM comptes WHERE courriel = ?", email)
                    jdbc.update("DELETE FROM randonneurs WHERE courriel = ?", email)
                }
                codes.forEach { jdbc.update("DELETE FROM invitations WHERE code = ?", it) }
            }
        }
    }
}
