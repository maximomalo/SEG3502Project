package contracts.steps

import application.dtos.queries.RegisterForHikeDto
import application.usecases.implementation.RegisterForHikeImpl
import domain.authentication.AuthFacade
import domain.hikers.*
import domain.hikes.*
import domain.notifications.NotificationFacade
import domain.registrations.*
import domain.trails.*
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then
import org.junit.Assert.*
import stubs.*
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

class RegisterForHikeSteps(
    private val etat: EtatRandonneeScenario,
    private val resultat: ResultatCommandeScenario
) {
    private val clock = Clock.fixed(
        Instant.parse("2026-10-16T16:00:00Z"),
        ZoneId.of("America/Toronto")
    )

    private val maintenant = ZonedDateTime.now(clock)

    private val randonneurId = UUID.randomUUID()
    private val randonneeId = UUID.randomUUID()
    private val sentierId = UUID.randomUUID()

    private var adhesion = StatutAdhesion.ACTIVE
    private var niveau = NiveauHabilete.INTERMEDIAIRE
    private var difficulte = Difficulte.MODERE
    private var dateLimite = maintenant.plusDays(1)
    private var capacite = 3
    private var nombreInitial = 0
    private var doublon = false

    private var erreur: IllegalArgumentException?
        get() = resultat.erreur
        set(value) {
            resultat.erreur = value
        }
    private var inscriptionAvant: Inscription? = null
    private lateinit var randonnee: Randonnee

    private val inscriptions = InscriptionRepositoryStub()
    private val randonneurs = RandonneurRepositoryStub()
    private val randonnees = RandonneeRepositoryStub()
    private val sentiers = SentierRepositoryStub()
    private val notifications = NotificationRepositoryStub()
    private val courriel = ServiceCourrielStub()
    private val events = EventPublisherStub()

    private val facadeRandonneurs = RandonneurFacade(
        randonneurs,
        InvitationRepositoryStub(),
        RandonneurFactoryStub(),
        AuthFacade(
            CompteRepositoryStub(),
            ServiceHachageStub()
        ),
        events
    )

    private val facadeNotifications = NotificationFacade(
        notifications,
        NotificationFactoryStub(clock),
        courriel,
        inscriptions,
        randonneurs,
        events
    )

    private val useCase = RegisterForHikeImpl(
        InscriptionFacade(
            inscriptions,
            InscriptionFactoryStub(clock),
            facadeRandonneurs,
            RandonneeFacade(randonnees, events, clock),
            SentierFacade(sentiers),
            facadeNotifications,
            events,
            clock
        )
    )

    @Given("un randonneur connecté avec une adhésion active")
    fun randonneurActif() {
        adhesion = StatutAdhesion.ACTIVE
    }

    @Given("un niveau admissible pour la randonnée")
    fun niveauAdmissible() {
        niveau = NiveauHabilete.INTERMEDIAIRE
        difficulte = Difficulte.MODERE
    }

    @Given("aucune inscription confirmée ou en attente pour cette randonnée")
    fun sansInscription() {
        doublon = false
    }

    @Given("une date limite d'inscription non atteinte")
    fun dateLimiteNonAtteinte() {
        dateLimite = maintenant.plusDays(1)
    }

    @Given("une randonnée ouverte avec deux places disponibles")
    fun deuxPlaces() {
        etat.statut = StatutRandonnee.OUVERTE
        capacite = 3
        nombreInitial = 1
    }

    @Given("une randonnée ouverte avec une seule place disponible")
    fun dernierePlace() {
        etat.statut = StatutRandonnee.OUVERTE
        capacite = 2
        nombreInitial = 1
    }

    @Given("son adhésion est maintenant expirée")
    fun adhesionExpiree() {
        adhesion = StatutAdhesion.EXPIREE
    }

    @Given("une difficulté supérieure de deux niveaux à son habileté")
    fun niveauInsuffisant() {
        niveau = NiveauHabilete.DEBUTANT
        difficulte = Difficulte.DIFFICILE
    }

    @Given("une inscription déjà confirmée pour cette randonnée")
    fun inscriptionExistante() {
        doublon = true
    }


    fun dateLimiteAtteinte() {
        dateLimite = maintenant
    }

    @When("le randonneur demande son inscription")
    fun demanderInscription() {
        if (etat.dateLimiteAtteinte) {
            dateLimite = maintenant
        }
        preparerDonnees()

        inscriptionAvant = inscriptions.findActive(
            randonneeId,
            randonneurId
        )

        try {
            useCase.registerForHike(
                RegisterForHikeDto(
                    hikerId = randonneurId.toString(),
                    hikeId = randonneeId.toString()
                )
            )
        } catch (exception: IllegalArgumentException) {
            erreur = exception
            verifierRefus()
        }
    }

    private fun preparerDonnees() {
        randonneurs.save(
            Randonneur(
                id = randonneurId,
                courrielInitial = Courriel("membre@example.com"),
                nomInitial = "Membre Test",
                dateNaissance = LocalDate.of(1990, 1, 1),
                niveauInitial = niveau,
                adhesionInitiale = adhesion,
                contactUrgenceInitial = ContactUrgence(
                    "Contact",
                    "6135550100",
                    "Parent"
                ),
                decharge = Decharge(maintenant.minusDays(10))
            )
        )

        sentiers.save(
            Sentier(
                id = sentierId,
                identifiantCCN = "CCN-TEST",
                nom = "Sentier de test",
                difficulte = difficulte,
                randonneePermise = true,
                saisonsOuverture = setOf(Saison.AUTOMNE),
                derniereActualisation = maintenant,
                pointDepart = PointDepart(
                    "Départ",
                    45.5,
                    -75.8
                ),
                periodesOuverture = listOf(
                    PeriodeOuverture(
                        LocalDate.of(2026, 1, 1),
                        LocalDate.of(2026, 12, 31)
                    )
                )
            )
        )

        randonnee = Randonnee(
            id = randonneeId,
            titre = "Randonnée de test",
            description = "Test d'inscription",
            sentierId = sentierId,
            organisateurId = UUID.randomUUID(),
            dateDebut = maintenant.plusDays(3),
            duree = 120,
            capacite = capacite,
            dateLimite = dateLimite,
            statutInitial = etat.statut,
            clock = clock
        )

        randonnees.save(randonnee)

        val totalInitial = if (
            etat.statut == StatutRandonnee.COMPLETE
        ) {
            capacite
        } else {
            nombreInitial
        }

        repeat(totalInitial) { index ->
            inscriptions.save(
                nouvelleInscription(
                    UUID.randomUUID(),
                    StatutInscription.CONFIRMEE,
                    index + 1
                )
            )
        }

        if (etat.statut == StatutRandonnee.COMPLETE) {
            inscriptions.save(
                nouvelleInscription(
                    UUID.randomUUID(),
                    StatutInscription.EN_ATTENTE,
                    1
                )
            )
        }

        if (doublon) {
            inscriptions.save(
                nouvelleInscription(
                    randonneurId,
                    StatutInscription.CONFIRMEE,
                    1
                )
            )
        }
    }

    private fun nouvelleInscription(
        membreId: UUID,
        statut: StatutInscription,
        ordre: Int
    ): Inscription {
        return Inscription(
            id = UUID.randomUUID(),
            randonneeId = randonneeId,
            randonneurId = membreId,
            dateDemande = maintenant.minusMinutes(ordre.toLong()),
            statutInitial = statut,
            positionInitiale = if (
                statut == StatutInscription.EN_ATTENTE
            ) {
                ordre
            } else {
                null
            },
            clock = clock
        )
    }

    private fun inscriptionActuelle(): Inscription {
        return requireNotNull(
            inscriptions.findActive(randonneeId, randonneurId)
        )
    }

    @Then("son inscription est confirmée avec sa date et son heure")
    fun confirmationAvecDate() {
        verifierConfirmation()
        assertEquals(maintenant, inscriptionActuelle().dateDemande)
    }

    @Then("son inscription est confirmée")
    fun verifierConfirmation() {
        assertNull(erreur)

        assertEquals(
            StatutInscription.CONFIRMEE,
            inscriptionActuelle().statut
        )

        assertEquals(1, events.inscriptionsConfirmees.size)

        assertEquals(
            inscriptionActuelle().id,
            events.inscriptionsConfirmees.single().inscriptionId
        )
    }

    @Then("une seule place reste disponible")
    fun unePlaceRestante() {
        assertEquals(
            1,
            capacite - inscriptions.countConfirmed(randonneeId)
        )
    }

    @Then("un courriel de confirmation est envoyé")
    fun courrielConfirmation() {
        assertEquals(1, courriel.envoyes.size)

        assertEquals(
            "membre@example.com",
            courriel.envoyes.single().destinataire
        )

        assertEquals(
            "Confirmation d'inscription",
            courriel.envoyes.single().message.objet
        )

        assertEquals(1, events.notificationsEnvoyees.size)
    }

    @Then("la randonnée devient complète")
    fun randonneeComplete() {
        assertEquals(
            StatutRandonnee.COMPLETE,
            randonnee.statut
        )

        assertEquals(
            capacite,
            inscriptions.countConfirmed(randonneeId)
        )

        assertEquals(1, events.changementsStatut.size)
    }

    @Then("il est ajouté à la fin de la liste d'attente")
    fun verifierAttente() {
        assertNull(erreur)

        val inscription = inscriptionActuelle()

        assertEquals(
            StatutInscription.EN_ATTENTE,
            inscription.statut
        )

        assertEquals(2, inscription.positionAttente)

        assertEquals(
            inscription.id,
            inscriptions.findWaiting(randonneeId).last().id
        )

        assertEquals(1, events.inscriptionsEnAttente.size)
        assertTrue(events.inscriptionsConfirmees.isEmpty())
    }

    @Then("un courriel indique sa position")
    fun courrielPosition() {
        assertEquals(1, courriel.envoyes.size)

        assertEquals(
            "membre@example.com",
            courriel.envoyes.single().destinataire
        )

        assertTrue(
            courriel.envoyes.single().message.corps.contains(
                "votre position dans la liste d'attente est 2."
            )
        )
    }


    fun verifierRefus() {
        assertNotNull(erreur)
        assertTrue(courriel.tentatives.isEmpty())
        assertTrue(events.inscriptionsConfirmees.isEmpty())
        assertTrue(events.inscriptionsEnAttente.isEmpty())
        assertTrue(events.changementsStatut.isEmpty())
        assertEquals(etat.statut, randonnee.statut)
    }

    @Then("aucune inscription n'est créée")
    fun aucuneInscription() {
        assertNull(
            inscriptions.findActive(randonneeId, randonneurId)
        )
    }

    @Then("aucune inscription supplémentaire n'est créée")
    fun aucunDoublon() {
        assertSame(
            inscriptionAvant,
            inscriptionActuelle()
        )

        assertEquals(
            nombreInitial + 1,
            inscriptions.countConfirmed(randonneeId)
        )
    }
}