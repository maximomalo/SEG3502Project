package contracts.steps

import application.dtos.queries.CancelHikeDto
import application.usecases.implementation.CancelHikeImpl
import domain.authentication.AuthFacade
import domain.authentication.Compte
import domain.authentication.Role
import domain.hikers.*
import domain.hikes.*
import domain.notifications.NotificationFacade
import domain.registrations.*
import domain.trails.SentierFacade
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then
import org.junit.Assert.*
import stubs.*
import java.time.*
import java.util.UUID

class CancelHikeSteps(
    private val acteur: EtatActeurScenario,
    private val resultat: ResultatCommandeScenario
) {
    private val clock = Clock.fixed(
        Instant.parse("2026-10-16T16:00:00Z"),
        ZoneId.of("America/Toronto")
    )
    private val maintenant = ZonedDateTime.now(clock)

    private val organisateurId = UUID.randomUUID()
    private val randonneeId = UUID.randomUUID()
    private val premierId = UUID.randomUUID()
    private val deuxiemeId = UUID.randomUUID()
    private val ancienParticipantId = UUID.randomUUID()

    private var responsable = true
    private var debut = maintenant.plusDays(3)
    private var motif = "Conditions météo dangereuses"

    private lateinit var auteurId: UUID
    private lateinit var randonnee: Randonnee
    private lateinit var confirmee: Inscription
    private lateinit var attente: Inscription
    private lateinit var dejaAnnulee: Inscription

    private val membres = RandonneurRepositoryStub()
    private val comptes = CompteRepositoryStub()
    private val randonnees = RandonneeRepositoryStub()
    private val inscriptions = InscriptionRepositoryStub()
    private val courriel = ServiceCourrielStub()
    private val notifications = NotificationRepositoryStub()
    private val events = EventPublisherStub()

    private val compteOrganisateur = Compte(
        id = UUID.randomUUID(),
        randonneurId = organisateurId,
        courriel = "organisateur@example.com",
        motDePasseHash = "TEST-HASH",
        rolesInitiaux = setOf(Role.RANDONNEUR, Role.ORGANISATEUR)
    )

    private val compteAutreOrganisateur = Compte(
        id = UUID.randomUUID(),
        randonneurId = UUID.randomUUID(),
        courriel = "autre@example.com",
        motDePasseHash = "TEST-HASH",
        rolesInitiaux = setOf(Role.RANDONNEUR, Role.ORGANISATEUR)
    )

    private val compteAdmin = Compte(
        id = UUID.randomUUID(),
        randonneurId = UUID.randomUUID(),
        courriel = "admin@example.com",
        motDePasseHash = "TEST-HASH",
        rolesInitiaux = setOf(Role.ADMINISTRATEUR)
    )

    private val auth = AuthFacade(comptes, ServiceHachageStub())

    private val facadeNotifications = NotificationFacade(
        notifications,
        NotificationFactoryStub(clock),
        courriel,
        inscriptions,
        membres,
        events
    )

    private lateinit var facadeInscriptions: InscriptionFacade

    private val facadeRandonnees = RandonneeFacade(
        repository = randonnees,
        eventPublisher = events,
        clock = clock,
        auth = auth,
        annulerInscriptions = { id ->
            facadeInscriptions.annulerPourRandonnee(id)
        },
        notifications = facadeNotifications
    )

    private val useCase = CancelHikeImpl(facadeRandonnees)

    init {
        comptes.save(compteOrganisateur)
        comptes.save(compteAutreOrganisateur)
        comptes.save(compteAdmin)

        facadeInscriptions = InscriptionFacade(
            inscriptions,
            InscriptionFactoryStub(clock),
            RandonneurFacade(
                membres,
                InvitationRepositoryStub(),
                RandonneurFactoryStub(),
                auth,
                events,
                clock
            ),
            facadeRandonnees,
            SentierFacade(SentierRepositoryStub()),
            facadeNotifications,
            events,
            clock
        )
    }

    @Given("un organisateur connecté responsable de la randonnée")
    fun organisateurResponsable() {
        acteur.administrateur = false
        responsable = true
    }

    @Given("une randonnée non annulée qui n'a pas encore commencé")
    fun randonneeFutureNonAnnulee() {
        debut = maintenant.plusDays(3)
    }

    @Given("des inscriptions confirmées et en attente")
    fun participantsPresents() {
        // Les deux inscriptions sont préparées avant la commande.
    }

    @Given("un organisateur connecté qui n'est pas responsable de la randonnée")
    fun autreOrganisateur() {
        acteur.administrateur = false
        responsable = false
    }

    @Given("cet organisateur n'est pas administrateur")
    fun organisateurSansRoleAdmin() {
        assertFalse(acteur.administrateur)
    }

    @Given("une randonnée qui n'a pas encore commencé")
    fun randonneeFuture() {
        debut = maintenant.plusDays(3)
    }

    @Given("une randonnée qui a déjà commencé")
    fun randonneeCommencee() {
        debut = maintenant.minusMinutes(1)
    }

    private fun ajouterMembre(id: UUID) {
        membres.save(
            Randonneur(
                id = id,
                courrielInitial = Courriel("$id@example.com"),
                nomInitial = "Membre Test",
                dateNaissance = LocalDate.of(1990, 1, 1),
                niveauInitial = NiveauHabilete.INTERMEDIAIRE,
                adhesionInitiale = StatutAdhesion.ACTIVE,
                contactUrgenceInitial = ContactUrgence(
                    "Contact", "6135550100", "Parent"
                ),
                decharge = Decharge(maintenant.minusDays(10))
            )
        )
    }

    private fun ajouterInscription(
        membreId: UUID,
        statut: StatutInscription
    ): Inscription {
        val inscription = Inscription(
            id = UUID.randomUUID(),
            randonneeId = randonneeId,
            randonneurId = membreId,
            dateDemande = maintenant.minusDays(5),
            statutInitial = statut,
            positionInitiale = if (
                statut == StatutInscription.EN_ATTENTE
            ) 1 else null,
            clock = clock
        )

        inscriptions.save(inscription)
        return inscription
    }

    private fun preparerDonnees() {
        ajouterMembre(premierId)
        ajouterMembre(deuxiemeId)
        ajouterMembre(ancienParticipantId)

        auteurId = when {
            acteur.administrateur -> compteAdmin.id
            responsable -> compteOrganisateur.id
            else -> compteAutreOrganisateur.id
        }

        randonnee = Randonnee(
            id = randonneeId,
            titre = "Randonnée Test",
            description = "Test d'annulation",
            sentierId = UUID.randomUUID(),
            organisateurId = organisateurId,
            dateDebut = debut,
            duree = 120,
            capacite = 1,
            dateLimite = debut.minusDays(1),
            statutInitial = StatutRandonnee.COMPLETE,
            clock = clock
        )
        randonnees.save(randonnee)

        confirmee = ajouterInscription(
            premierId,
            StatutInscription.CONFIRMEE
        )
        attente = ajouterInscription(
            deuxiemeId,
            StatutInscription.EN_ATTENTE
        )
        dejaAnnulee = ajouterInscription(
            ancienParticipantId,
            StatutInscription.ANNULEE
        )
    }

    private fun executer() {
        preparerDonnees()
        resultat.erreur = null

        try {
            useCase.cancelHike(
                CancelHikeDto(
                    hikeId = randonneeId.toString(),
                    actorId = auteurId.toString(),
                    reason = motif
                )
            )
        } catch (exception: IllegalArgumentException) {
            resultat.erreur = exception
        }
    }

    @When("l'organisateur confirme l'annulation avec un motif")
    fun annulationOrganisateur() {
        executer()
    }

    @When("l'administrateur confirme l'annulation avec un motif")
    fun annulationAdministrateur() {
        executer()
    }

    @When("cet organisateur demande son annulation")
    fun annulationAutreOrganisateur() {
        executer()
    }

    @When("l'administrateur confirme l'annulation avec un motif vide")
    fun annulationSansMotif() {
        motif = " "
        executer()
    }

    @When("l'administrateur demande son annulation avec un motif")
    fun demanderAnnulationAdministrateur() {
        executer()
    }

    @Then("la randonnée devient annulée")
    fun verifierAnnulation() {
        assertNull(resultat.erreur)
        assertEquals(StatutRandonnee.ANNULEE, randonnee.statut)
        assertEquals(2, randonnees.nombreSauvegardes)

        val evenement = events.randonneesAnnulees.single()
        assertEquals(randonneeId, evenement.randonneeId)
        assertEquals(auteurId, evenement.auteurId)
        assertEquals(motif, evenement.motif)
    }

    @Then("toutes ses inscriptions confirmées et en attente deviennent annulées")
    fun verifierToutesInscriptionsAnnulees() {
        verifierInscriptionsAnnulees()
    }

    @Then("ses inscriptions confirmées et en attente deviennent annulées")
    fun verifierInscriptionsAnnulees() {
        assertEquals(StatutInscription.ANNULEE, confirmee.statut)
        assertEquals(StatutInscription.ANNULEE, attente.statut)
        assertNull(attente.positionAttente)
        assertEquals(0, inscriptions.countConfirmed(randonneeId))
        assertTrue(inscriptions.findWaiting(randonneeId).isEmpty())

        assertEquals(
            setOf(confirmee.id, attente.id),
            events.inscriptionsAnnulees.map { it.inscriptionId }.toSet()
        )

        assertEquals(1, confirmee.changementsStatut.size)
        assertEquals(1, attente.changementsStatut.size)
        assertTrue(dejaAnnulee.changementsStatut.isEmpty())
    }

    @Then("les personnes concernées reçoivent un courriel contenant le motif")
    fun verifierCourriels() {
        assertEquals(2, courriel.envoyes.size)

        assertEquals(
            setOf("$premierId@example.com", "$deuxiemeId@example.com"),
            courriel.envoyes.map { it.destinataire }.toSet()
        )

        courriel.envoyes.forEach {
            assertEquals("Annulation de randonnée", it.message.objet)
            assertTrue(it.message.corps.contains(motif))
        }

        assertEquals(2, events.notificationsEnvoyees.size)
    }

    @Then("le changement de statut est enregistré avec l'ancien statut, le nouveau statut, la date, l'heure, l'auteur et le motif")
    fun verifierHistorique() {
        val changement = randonnee.changementsStatut.single()

        assertEquals(StatutRandonnee.COMPLETE, changement.ancienStatut)
        assertEquals(StatutRandonnee.ANNULEE, changement.nouveauStatut)
        assertEquals(maintenant, changement.dateHeure)
        assertEquals(auteurId, changement.auteurId)
        assertEquals(motif, changement.motif)

        assertEquals(
            changement,
            events.changementsStatut.single().changement
        )
    }

    @Then("le changement de statut est enregistré avec l'administrateur comme auteur et le motif")
    fun verifierHistoriqueAdministrateur() {
        assertEquals(compteAdmin.id, auteurId)
        verifierHistorique()
    }

    @Then("la randonnée et ses inscriptions restent dans l'historique")
    fun verifierConservation() {
        assertSame(randonnee, randonnees.findById(randonneeId))
        assertSame(confirmee, inscriptions.findById(confirmee.id))
        assertSame(attente, inscriptions.findById(attente.id))
        assertSame(dejaAnnulee, inscriptions.findById(dejaAnnulee.id))
    }

    @Then("la randonnée et ses inscriptions restent inchangées")
    fun verifierAucunChangement() {
        assertEquals(StatutRandonnee.COMPLETE, randonnee.statut)
        assertTrue(randonnee.changementsStatut.isEmpty())
        assertEquals(1, randonnees.nombreSauvegardes)

        assertEquals(StatutInscription.CONFIRMEE, confirmee.statut)
        assertEquals(StatutInscription.EN_ATTENTE, attente.statut)
        assertEquals(1, attente.positionAttente)

        assertTrue(confirmee.changementsStatut.isEmpty())
        assertTrue(attente.changementsStatut.isEmpty())
        assertTrue(events.randonneesAnnulees.isEmpty())
        assertTrue(events.inscriptionsAnnulees.isEmpty())
        assertTrue(events.changementsStatut.isEmpty())
        assertTrue(courriel.tentatives.isEmpty())
    }
}