package contracts.steps

import application.dtos.queries.CloseHikeDto
import application.usecases.implementation.CloseHikeImpl
import domain.hikes.*
import io.cucumber.java.PendingException
import io.cucumber.java.en.Given
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Quand
import org.junit.Assert.*
import stubs.EventPublisherStub
import stubs.RandonneeRepositoryStub
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

class CloseHikeSteps(private val etat: EtatRandonneeScenario) {
    private val clock = Clock.fixed(
        Instant.parse("2026-10-16T16:00:00Z"),
        ZoneId.of("America/Toronto")
    )

    private val maintenant = ZonedDateTime.now(clock)
    private var statutInitial: StatutRandonnee
        get() = etat.statut
        set(value) {
            etat.statut = value
        }
    private var dateLimite = maintenant.minusDays(1)

    private val repository = RandonneeRepositoryStub()
    private val events = EventPublisherStub()

    private lateinit var randonnee: Randonnee

    @Given("une randonnée ouverte")
    fun randonneeOuverte() {
        statutInitial = StatutRandonnee.OUVERTE
    }

    @Given("une randonnée complète")
    fun randonneeComplete() {
        statutInitial = StatutRandonnee.COMPLETE
    }

    @Given("une randonnée annulée")
    fun randonneeAnnulee() {
        statutInitial = StatutRandonnee.ANNULEE
    }

    @Given("une randonnée déjà fermée")
    fun randonneeFermee() {
        statutInitial = StatutRandonnee.FERMEE
    }

    @Given("sa date limite d'inscription est atteinte")
    fun dateLimiteAtteinte() {
        dateLimite = maintenant
    }

    @Given("sa date limite d'inscription est dépassée")
    fun dateLimiteDepassee() {
        dateLimite = maintenant.minusHours(1)
    }

    @Given("sa date limite d'inscription n'est pas atteinte")
    fun dateLimiteFuture() {
        dateLimite = maintenant.plusHours(1)
    }

    @Quand("le système demande la fermeture de la randonnée")
    fun demanderFermeture() {
        randonnee = Randonnee(
            id = UUID.randomUUID(),
            titre = "Randonnée de test",
            description = "Test de fermeture",
            sentierId = UUID.randomUUID(),
            organisateurId = UUID.randomUUID(),
            dateDebut = maintenant.plusDays(2),
            duree = 120,
            capacite = 10,
            dateLimite = dateLimite,
            statutInitial = statutInitial,
            clock = clock
        )

        repository.save(randonnee)

        val facade = RandonneeFacade(repository, events, clock)
        val useCase = CloseHikeImpl(facade)

        useCase.closeHike(CloseHikeDto(randonnee.id.toString()))
    }

    @Alors("son statut devient fermé")
    fun verifierFermeture() {
        assertEquals(StatutRandonnee.FERMEE, randonnee.statut)
        assertEquals(2, repository.nombreSauvegardes)
        assertEquals(1, randonnee.changementsStatut.size)
        assertEquals(1, events.randonneesFermees.size)
        assertEquals(1, events.changementsStatut.size)

        assertEquals(
            randonnee.id,
            events.randonneesFermees.single().randonneeId
        )
    }

    @Alors("son statut reste ouvert")
    fun verifierStatutOuvert() {
        assertEquals(StatutRandonnee.OUVERTE, randonnee.statut)
    }

    @Alors("son statut reste annulé")
    fun verifierStatutAnnule() {
        assertEquals(StatutRandonnee.ANNULEE, randonnee.statut)
    }

    @Alors("son statut reste fermé")
    fun verifierStatutFerme() {
        assertEquals(StatutRandonnee.FERMEE, randonnee.statut)
    }

    @Alors("aucun changement de statut n'est enregistré")
    fun verifierAucunChangement() {
        assertTrue(randonnee.changementsStatut.isEmpty())
        assertTrue(events.randonneesFermees.isEmpty())
        assertTrue(events.changementsStatut.isEmpty())
        assertEquals(1, repository.nombreSauvegardes)
    }

    @Alors("aucun changement de statut supplémentaire n'est enregistré")
    fun verifierAucunChangementSupplementaire() {
        verifierAucunChangement()
    }

    @Alors("le changement de statut est enregistré avec l'ancien statut, le nouveau statut, la date, l'heure et le système comme responsable")
    fun verifierHistoriqueComplet() {
        val changement = randonnee.changementsStatut.single()

        assertEquals(statutInitial, changement.ancienStatut)
        assertEquals(StatutRandonnee.FERMEE, changement.nouveauStatut)
        assertEquals(maintenant, changement.dateHeure)
        assertNull(changement.auteurId)
        assertNull(changement.motif)

        assertEquals(
            changement,
            events.changementsStatut.single().changement
        )
    }

    @Alors("le changement de statut est enregistré avec le système comme responsable")
    fun verifierResponsable() {
        verifierHistoriqueComplet()
    }

    @Alors("les nouvelles inscriptions sont bloquées")
    fun verifierInscriptionsBloquees() {
        VerificationBlocageFermeture().verifier(
            randonnee,
            clock,
            annulation = false
        )
    }

    @Alors("les annulations d'inscription sont bloquées")
    fun verifierAnnulationsBloquees() {
        VerificationBlocageFermeture().verifier(
            randonnee,
            clock,
            annulation = true
        )
    }
}