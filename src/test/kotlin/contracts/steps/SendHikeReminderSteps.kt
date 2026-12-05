package contracts.steps

import application.dtos.queries.SendHikeReminderDto
import application.usecases.implementation.SendHikeReminderImpl
import domain.authentication.AuthFacade
import domain.hikers.*
import domain.hikes.*
import domain.notifications.*
import domain.registrations.*
import domain.trails.*
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then
import org.junit.Assert.*
import stubs.*
import java.time.*
import java.util.UUID

class SendHikeReminderSteps {
    private val clock = Clock.fixed(
        Instant.parse("2026-10-16T16:00:00Z"),
        ZoneId.of("America/Toronto")
    )

    private val maintenant = ZonedDateTime.now(clock)
    private val dateExecution = maintenant.toLocalDate()
    private val randonneeId = UUID.randomUUID()
    private val sentierId = UUID.randomUUID()

    private var joursAvantRandonnee = 1L
    private var statut = StatutRandonnee.FERMEE
    private var nombreConfirmes = 2
    private var ajouterAutresInscriptions = false

    private val membres = RandonneurRepositoryStub()
    private val randonnees = RandonneeRepositoryStub()
    private val sentiers = SentierRepositoryStub()
    private val inscriptions = InscriptionRepositoryStub()
    private val notifications = NotificationRepositoryStub()
    private val courriel = ServiceCourrielStub()
    private val meteo = ServiceMeteoStub()
    private val events = EventPublisherStub()

    private val destinatairesConfirmes = mutableSetOf<String>()
    private val destinatairesExclus = mutableSetOf<String>()

    private lateinit var debut: ZonedDateTime
    private lateinit var facadeInscriptions: InscriptionFacade

    private val facadeRandonnees = RandonneeFacade(
        randonnees,
        events,
        clock
    )

    private val facadeNotifications = NotificationFacade(
        repository = notifications,
        factory = NotificationFactoryStub(clock),
        serviceCourriel = courriel,
        inscriptions = inscriptions,
        randonneurs = membres,
        eventPublisher = events,
        randonneesRappels = facadeRandonnees,
        confirmesRappels = { id ->
            facadeInscriptions.trouverConfirmes(id)
        },
        sentiersRappels = SentierFacade(sentiers),
        serviceMeteo = meteo
    )

    private val useCase = SendHikeReminderImpl(facadeNotifications)

    init {
        facadeInscriptions = InscriptionFacade(
            inscriptions,
            InscriptionFactoryStub(clock),
            RandonneurFacade(
                membres,
                InvitationRepositoryStub(),
                RandonneurFactoryStub(),
                AuthFacade(
                    CompteRepositoryStub(),
                    ServiceHachageStub()
                ),
                events,
                clock
            ),
            facadeRandonnees,
            SentierFacade(sentiers),
            facadeNotifications,
            events,
            clock
        )
    }

    @Given("^une exécution à l'heure fixe prévue selon le fuseau America/Toronto$")
    fun executionPrevue() {
        assertEquals(
            ZoneId.of("America/Toronto"),
            maintenant.zone
        )
    }

    @Given("une randonnée non annulée prévue le lendemain")
    fun randonneeDemain() {
        joursAvantRandonnee = 1
        statut = StatutRandonnee.FERMEE
    }

    @Given("des inscriptions confirmées, en attente et annulées")
    fun inscriptionsDiverses() {
        nombreConfirmes = 2
        ajouterAutresInscriptions = true
    }

    @Given("une inscription confirmée")
    fun unParticipant() {
        nombreConfirmes = 1
    }

    @Given("des prévisions annonçant de la {string}")
    fun precipitations(type: String) {
        require(type == "pluie" || type == "neige")

        meteo.resultat = Previsions(
            pluie = type == "pluie",
            neige = type == "neige"
        )
    }

    @Given("des prévisions sans pluie ni neige")
    fun tempsSansPrecipitations() {
        meteo.resultat = Previsions(
            pluie = false,
            neige = false
        )
    }

    @Given("un service météo indisponible")
    fun meteoIndisponible() {
        meteo.indisponible = true
    }

    @Given("une randonnée annulée prévue le lendemain")
    fun randonneeAnnuleeDemain() {
        joursAvantRandonnee = 1
        statut = StatutRandonnee.ANNULEE
    }

    @Given("une randonnée prévue dans trois jours")
    fun randonneeAutreDate() {
        joursAvantRandonnee = 3
    }

    @Given("le service de courriel refuse l'envoi")
    fun courrielRefuse() {
        courriel.accepterEnvoi = false
    }

    private fun ajouterParticipant(statut: StatutInscription) {
        val membreId = UUID.randomUUID()
        val email = "$membreId@example.com"

        membres.save(
            Randonneur(
                id = membreId,
                courrielInitial = Courriel(email),
                nomInitial = "Membre Test",
                dateNaissance = LocalDate.of(1990, 1, 1),
                niveauInitial = NiveauHabilete.INTERMEDIAIRE,
                adhesionInitiale = StatutAdhesion.ACTIVE,
                contactUrgenceInitial = ContactUrgence(
                    "Contact",
                    "6135550100",
                    "Parent"
                ),
                decharge = Decharge(maintenant.minusDays(10))
            )
        )

        inscriptions.save(
            Inscription(
                id = UUID.randomUUID(),
                randonneeId = randonneeId,
                randonneurId = membreId,
                dateDemande = maintenant.minusDays(5),
                statutInitial = statut,
                positionInitiale = if (
                    statut == StatutInscription.EN_ATTENTE
                ) {
                    1
                } else {
                    null
                },
                clock = clock
            )
        )

        if (statut == StatutInscription.CONFIRMEE) {
            destinatairesConfirmes.add(email)
        } else {
            destinatairesExclus.add(email)
        }
    }

    private fun preparerDonnees() {
        debut = maintenant.plusDays(joursAvantRandonnee)

        sentiers.save(
            Sentier(
                id = sentierId,
                identifiantCCN = "CCN-TEST",
                nom = "Sentier du Lac",
                difficulte = Difficulte.MODERE,
                randonneePermise = true,
                saisonsOuverture = setOf(Saison.AUTOMNE),
                derniereActualisation = maintenant,
                pointDepart = PointDepart(
                    "Stationnement du Lac",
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

        randonnees.save(
            Randonnee(
                id = randonneeId,
                titre = "Sortie au Lac",
                description = "Randonnée Test",
                sentierId = sentierId,
                organisateurId = UUID.randomUUID(),
                dateDebut = debut,
                duree = 120,
                capacite = 10,
                dateLimite = debut.minusDays(1),
                statutInitial = statut,
                clock = clock
            )
        )

        repeat(nombreConfirmes) {
            ajouterParticipant(StatutInscription.CONFIRMEE)
        }

        if (ajouterAutresInscriptions) {
            ajouterParticipant(StatutInscription.EN_ATTENTE)
            ajouterParticipant(StatutInscription.ANNULEE)
        }
    }

    @When("le système demande l'envoi des rappels")
    fun envoyerRappels() {
        preparerDonnees()

        useCase.sendHikeReminders(
            SendHikeReminderDto(dateExecution)
        )
    }

    @Then("les prévisions météo sont demandées pour le point de départ et la date de la randonnée")
    fun verifierDemandeMeteo() {
        val demande = meteo.appels.single()

        assertEquals(debut.toLocalDate(), demande.date)

        assertEquals(
            "Stationnement du Lac (45.5, -75.8)",
            demande.point
        )
    }

    @Then("un rappel est transmis au service de courriel pour chaque inscription confirmée")
    fun verifierDestinataires() {
        assertEquals(nombreConfirmes, courriel.envoyes.size)

        assertEquals(
            destinatairesConfirmes,
            courriel.envoyes.map { it.destinataire }.toSet()
        )

        assertEquals(
            nombreConfirmes,
            events.notificationsCreees.size
        )

        assertEquals(
            nombreConfirmes,
            events.notificationsEnvoyees.size
        )
    }

    @Then("chaque rappel contient la date, l'heure de début, le sentier et le point de départ")
    fun verifierContenu() {
        assertEquals(nombreConfirmes, courriel.envoyes.size)

        courriel.envoyes.forEach {
            val corps = it.message.corps

            assertEquals(
                "Rappel de randonnée",
                it.message.objet
            )

            assertTrue(
                corps.contains(debut.toLocalDate().toString())
            )

            assertTrue(
                corps.contains(debut.toLocalTime().toString())
            )

            assertTrue(corps.contains("Sentier du Lac"))
            assertTrue(corps.contains("Stationnement du Lac"))
            assertTrue(corps.contains("45.5"))
            assertTrue(corps.contains("-75.8"))
        }
    }

    @Then("aucun rappel n'est envoyé aux inscriptions en attente ou annulées")
    fun verifierExclusions() {
        assertTrue(
            courriel.tentatives.none {
                it.destinataire in destinatairesExclus
            }
        )
    }

    @Then("le résultat de chaque tentative est enregistré")
    fun verifierResultats() {
        verifierEnvoisEnregistres()
    }

    @Then("le résultat de la tentative est enregistré")
    fun verifierResultat() {
        verifierEnvoisEnregistres()
    }

    private fun verifierEnvoisEnregistres() {
        assertEquals(
            nombreConfirmes,
            notifications.toutes.size
        )

        notifications.toutes.forEach {
            assertEquals(TypeNotification.RAPPEL, it.type)
            assertEquals(StatutEnvoi.ENVOYE, it.statut)

            val tentative = it.tentatives.single()

            assertTrue(tentative.succes)
            assertEquals(maintenant, tentative.dateHeure)
            assertNull(tentative.detailsErreur)
        }

        assertTrue(notifications.findPending().isEmpty())
    }

    @Then("le rappel contient un avertissement de {string}")
    fun verifierAvertissement(type: String) {
        assertEquals(nombreConfirmes, courriel.envoyes.size)

        courriel.envoyes.forEach {
            assertTrue(
                it.message.corps.contains(
                    "Avertissement : $type prévue."
                )
            )
        }
    }

    @Then("un rappel est transmis sans avertissement de pluie ou de neige")
    fun verifierTempsSec() {
        verifierSansAvertissement()
    }

    @Then("un rappel est transmis sans avertissement météo")
    fun verifierMeteoAbsente() {
        verifierSansAvertissement()
        assertTrue(meteo.indisponible)
        assertEquals(1, meteo.appels.size)
    }

    private fun verifierSansAvertissement() {
        verifierDestinataires()

        courriel.envoyes.forEach {
            assertFalse(
                it.message.corps.contains("Avertissement")
            )
        }
    }

    @Then("aucun rappel n'est envoyé pour cette randonnée")
    fun verifierAucunRappel() {
        assertTrue(courriel.tentatives.isEmpty())
        assertTrue(notifications.toutes.isEmpty())
        assertTrue(meteo.appels.isEmpty())
        assertTrue(events.notificationsCreees.isEmpty())
    }

    @Then("l'échec est enregistré")
    fun verifierEchec() {
        assertEquals(
            nombreConfirmes,
            courriel.tentatives.size
        )

        assertTrue(courriel.envoyes.isEmpty())

        assertEquals(
            nombreConfirmes,
            events.envoisEchoues.size
        )

        assertTrue(events.notificationsEnvoyees.isEmpty())

        notifications.toutes.forEach {
            assertEquals(StatutEnvoi.ECHEC, it.statut)
            assertFalse(it.tentatives.single().succes)
            assertNotNull(
                it.tentatives.single().detailsErreur
            )
        }
    }

    @Then("le message est conservé pour une nouvelle tentative")
    fun verifierConservation() {
        val messages = notifications.findPending()

        assertEquals(nombreConfirmes, messages.size)

        messages.forEach {
            assertEquals(randonneeId, it.randonneeId)
            assertEquals(TypeNotification.RAPPEL, it.type)
            assertTrue(
                it.contenu.corps.contains("Sentier du Lac")
            )
            assertEquals(StatutEnvoi.ECHEC, it.statut)
        }
    }
}