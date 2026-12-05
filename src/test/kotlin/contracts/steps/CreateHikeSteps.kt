package contracts.steps

import application.dtos.queries.CreateHikeDto
import application.usecases.implementation.CreateHikeImpl
import domain.authentication.AuthFacade
import domain.authentication.Compte
import domain.authentication.Role
import domain.hikers.*
import domain.hikes.*
import domain.trails.*
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then
import org.junit.Assert.*
import stubs.*
import java.time.*
import java.util.UUID

class CreateHikeSteps {
    private val clock = Clock.fixed(
        Instant.parse("2026-10-16T16:00:00Z"),
        ZoneId.of("America/Toronto")
    )

    private val maintenant = ZonedDateTime.now(clock)
    private val debut = maintenant.plusDays(20)
    private var dateLimite = debut.minusDays(10)

    private val organisateurId = UUID.randomUUID()
    private val sentierId = UUID.randomUUID()

    private var approuve = true
    private var expirationCertification = debut.toLocalDate().plusDays(1)
    private var niveauOrganisateur = NiveauHabilete.AVANCE
    private var saisons = setOf(Saison.AUTOMNE)
    private var randonneePermise = true
    private var copieDisponible = false

    private val sourceCCN = SourceSentiersCCNStub()
    private val sentiers = SentierRepositoryStub()
    private val membres = RandonneurRepositoryStub()
    private val comptes = CompteRepositoryStub()
    private val randonnees = RandonneeRepositoryStub()
    private val events = EventPublisherStub()

    private var erreur: IllegalArgumentException? = null

    private val useCase = CreateHikeImpl(
        RandonneeFacade(
            repository = randonnees,
            eventPublisher = events,
            clock = clock,
            factory = RandonneeFactoryStub(clock),
            randonneurs = RandonneurFacade(
                membres,
                InvitationRepositoryStub(),
                RandonneurFactoryStub(),
                AuthFacade(comptes, ServiceHachageStub()),
                events,
                clock
            ),
            sentiers = SentierFacade(
                sentiers,
                sourceCCN,
                events
            )
        )
    )

    @Given("un organisateur connecté et approuvé")
    fun organisateurApprouve() {
        approuve = true
    }

    @Given("une certification valide à la date prévue")
    fun certificationValide() {
        expirationCertification = debut.toLocalDate().plusDays(1)
    }

    @Given("un niveau d'organisateur suffisant pour le sentier")
    fun niveauSuffisant() {
        niveauOrganisateur = NiveauHabilete.AVANCE
    }

    @Given("un sentier CCN autorisant la randonnée et ouvert à la saison choisie")
    fun sentierDisponible() {
        randonneePermise = true
        saisons = setOf(Saison.AUTOMNE)
    }

    @Given("un titre, une description, une durée et une capacité valides")
    fun donneesValides() {
        // Les valeurs valides sont fournies dans la commande.
    }

    @Given("un début de randonnée dans le futur")
    fun debutFutur() {
        assertTrue(debut.isAfter(maintenant))
    }

    @Given("une date limite future située au plus 14 jours avant le début sans le dépasser")
    fun dateLimiteValide() {
        dateLimite = debut.minusDays(10)
    }

    @Given("la certification expire avant la randonnée")
    fun certificationExpiree() {
        expirationCertification = debut.toLocalDate().minusDays(1)
    }

    @Given("le niveau de l'organisateur est insuffisant pour le sentier")
    fun niveauInsuffisant() {
        niveauOrganisateur = NiveauHabilete.DEBUTANT
    }

    @Given("l'organisateur n'est plus approuvé")
    fun organisateurNonApprouve() {
        approuve = false
    }

    @Given("le sentier est fermé à la saison choisie")
    fun sentierFerme() {
        saisons = setOf(Saison.ETE)
    }

    @Given("le sentier n'autorise pas la randonnée")
    fun randonneeInterdite() {
        randonneePermise = false
    }

    @Given("une date limite antérieure à l'heure actuelle")
    fun dateLimitePassee() {
        dateLimite = maintenant.minusMinutes(1)
    }

    @Given("une date limite postérieure au début de la randonnée")
    fun dateLimiteApresDebut() {
        dateLimite = debut.plusMinutes(1)
    }

    @Given("une date limite située 15 jours avant le début")
    fun dateLimiteTropEloignee() {
        dateLimite = debut.minusDays(15)
    }

    @Given("une date limite future située exactement 14 jours avant le début")
    fun limiteQuatorzeJours() {
        dateLimite = debut.minusDays(14)
    }

    @Given("le service de la CCN est indisponible")
    fun ccnIndisponible() {
        sourceCCN.indisponible = true
    }

    @Given("une copie conservée contenant les informations nécessaires sur le sentier")
    fun copiePresente() {
        copieDisponible = true
    }

    @Given("aucune copie conservée contenant les informations nécessaires sur le sentier")
    fun aucuneCopie() {
        copieDisponible = false
    }

    private fun donneesSentier(): DonneesCCN {
        return DonneesCCN(
            id = sentierId,
            identifiantCCN = "CCN-TEST",
            nom = "Sentier Test",
            difficulte = Difficulte.MODERE,
            randonneePermise = randonneePermise,
            saisonsOuverture = saisons,
            derniereActualisation = maintenant,
            pointDepart = PointDepart("Départ", 45.5, -75.8),
            periodesOuverture = listOf(
                PeriodeOuverture(
                    LocalDate.of(2026, 1, 1),
                    LocalDate.of(2026, 12, 31)
                )
            )
        )
    }

    private fun preparerDonnees() {
        val organisateur = Randonneur(
            id = organisateurId,
            courrielInitial = Courriel("organisateur@example.com"),
            nomInitial = "Organisateur Test",
            dateNaissance = LocalDate.of(1990, 1, 1),
            niveauInitial = NiveauHabilete.AVANCE,
            adhesionInitiale = StatutAdhesion.ACTIVE,
            contactUrgenceInitial = ContactUrgence(
                "Contact",
                "6135550100",
                "Parent"
            ),
            decharge = Decharge(maintenant.minusDays(10))
        )

        organisateur.ajouterCertification(
            Certification(
                id = UUID.randomUUID(),
                numero = "CERT-TEST",
                dateDelivrance = maintenant.toLocalDate().minusYears(1),
                dateExpiration = expirationCertification,
                niveauOrganisateur = niveauOrganisateur
            )
        )

        membres.save(organisateur)

        val roles = if (approuve) {
            setOf(Role.RANDONNEUR, Role.ORGANISATEUR)
        } else {
            setOf(Role.RANDONNEUR)
        }

        comptes.save(
            Compte(
                id = UUID.randomUUID(),
                randonneurId = organisateurId,
                courriel = "organisateur@example.com",
                motDePasseHash = "TEST-HASH",
                rolesInitiaux = roles
            )
        )

        val donnees = donneesSentier()
        sourceCCN.donnees.add(donnees)

        if (copieDisponible) {
            sentiers.save(
                Sentier(
                    id = donnees.id,
                    identifiantCCN = donnees.identifiantCCN,
                    nom = donnees.nom,
                    difficulte = donnees.difficulte,
                    randonneePermise = donnees.randonneePermise,
                    saisonsOuverture = donnees.saisonsOuverture,
                    derniereActualisation = donnees.derniereActualisation,
                    pointDepart = donnees.pointDepart,
                    periodesOuverture = donnees.periodesOuverture
                )
            )
        }
    }

    @When("l'organisateur soumet le formulaire")
    fun soumettre() {
        preparerDonnees()

        try {
            useCase.createHike(
                CreateHikeDto(
                    organizerId = organisateurId.toString(),
                    trailId = sentierId.toString(),
                    title = "Nouvelle randonnée",
                    description = "Description de test",
                    startDateTime = debut,
                    durationMinutes = 120,
                    capacity = 10,
                    registrationDeadline = dateLimite
                )
            )
        } catch (exception: IllegalArgumentException) {
            erreur = exception
        }
    }

    private fun randonneeCreee(): Randonnee {
        val evenement = events.randonneesCreees.single()

        return requireNotNull(
            randonnees.findById(evenement.randonneeId)
        )
    }

    @Then("une randonnée avec un identifiant unique est créée")
    fun verifierCreation() {
        assertNull(erreur)
        assertEquals(1, events.randonneesCreees.size)
        assertEquals(1, randonnees.nombreSauvegardes)

        val randonnee = randonneeCreee()

        assertEquals(
            organisateurId,
            events.randonneesCreees.single().organisateurId
        )

        val changement = randonnee.changementsStatut.single()

        assertNull(changement.ancienStatut)
        assertEquals(
            StatutRandonnee.OUVERTE,
            changement.nouveauStatut
        )
        assertEquals(organisateurId, changement.auteurId)
        assertEquals(maintenant, changement.dateHeure)

        assertEquals(1, events.changementsStatut.size)
        assertEquals(
            randonnee.id,
            events.changementsStatut.single().randonneeId
        )
    }

    @Then("son statut est ouvert")
    fun verifierOuverte() {
        assertEquals(
            StatutRandonnee.OUVERTE,
            randonneeCreee().statut
        )
    }

    @Then("les informations saisies sont enregistrées")
    fun verifierInformations() {
        val randonnee = randonneeCreee()

        assertEquals("Nouvelle randonnée", randonnee.titre)
        assertEquals("Description de test", randonnee.description)
        assertEquals(sentierId, randonnee.sentierId)
        assertEquals(organisateurId, randonnee.organisateurId)
        assertEquals(debut, randonnee.dateDebut)
        assertEquals(dateLimite, randonnee.dateLimite)
        assertEquals(120, randonnee.duree)
        assertEquals(10, randonnee.capacite)
    }

    @Then("la création est refusée")
    fun verifierRefusCreation() {
        assertNotNull(erreur)
    }

    @Then("aucune randonnée n'est créée")
    fun aucuneCreation() {
        assertEquals(0, randonnees.nombreSauvegardes)
        assertTrue(events.randonneesCreees.isEmpty())
        assertTrue(events.changementsStatut.isEmpty())
    }

    @Then("les informations conservées sont utilisées pour valider le sentier")
    fun verifierCopieSecours() {
        assertTrue(sourceCCN.indisponible)
        assertTrue(sourceCCN.nombreAppels > 0)
        assertNotNull(sentiers.findById(sentierId))
        assertTrue(events.sentiersActualises.isEmpty())
        assertNull(erreur)
    }
}