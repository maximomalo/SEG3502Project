package contracts.steps

import application.dtos.queries.CancelRegistrationDto
import application.usecases.implementation.CancelRegistrationImpl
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
import java.time.*
import java.util.UUID

class CancelRegistrationSteps(
    private val etat: EtatRandonneeScenario,
    private val resultat: ResultatCommandeScenario
) {
    private val clock = Clock.fixed(
        Instant.parse("2026-10-16T16:00:00Z"),
        ZoneId.of("America/Toronto")
    )
    private val maintenant = ZonedDateTime.now(clock)

    private val membreId = UUID.randomUUID()
    private val autreMembreId = UUID.randomUUID()
    private val premierId = UUID.randomUUID()
    private val deuxiemeId = UUID.randomUUID()
    private val troisiemeId = UUID.randomUUID()
    private val randonneeId = UUID.randomUUID()
    private val sentierId = UUID.randomUUID()

    private var statutInitial = StatutInscription.CONFIRMEE
    private var appartientAutre = false
    private var avecAttente = false
    private var premiereAdhesionExpiree = false

    private lateinit var inscription: Inscription
    private lateinit var randonnee: Randonnee
    private lateinit var premiere: Inscription
    private lateinit var deuxieme: Inscription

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

    private val useCase = CancelRegistrationImpl(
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

    @Given("un randonneur connecté")
    fun randonneurConnecte() {
        resultat.erreur = null
    }

    @Given("une randonnée non annulée")
    fun randonneeNonAnnulee() {
        etat.statut = StatutRandonnee.COMPLETE
    }

    @Given("une date limite non atteinte")
    fun dateLimiteFuture() {
        etat.dateLimiteAtteinte = false
    }

    @Given("une inscription confirmée appartenant au randonneur")
    fun inscriptionConfirmee() {
        statutInitial = StatutInscription.CONFIRMEE
        appartientAutre = false
    }

    @Given("une randonnée complète sans personne en attente")
    fun sansAttente() {
        etat.statut = StatutRandonnee.COMPLETE
        avecAttente = false
    }

    @Given("une randonnée complète avec des personnes en attente")
    fun avecListeAttente() {
        etat.statut = StatutRandonnee.COMPLETE
        avecAttente = true
    }

    @Given("la première personne en attente est encore admissible")
    fun premiereAdmissible() {
        avecAttente = true
        premiereAdhesionExpiree = false
    }

    @Given("une première personne en attente dont l'adhésion est expirée")
    fun premiereExpiree() {
        avecAttente = true
        premiereAdhesionExpiree = true
    }

    @Given("une deuxième personne en attente encore admissible")
    fun deuxiemeAdmissible() {
        avecAttente = true
    }

    @Given("une inscription en attente appartenant au randonneur")
    fun inscriptionEnAttente() {
        statutInitial = StatutInscription.EN_ATTENTE
        appartientAutre = false
    }

    @Given("une inscription confirmée appartenant à un autre randonneur")
    fun inscriptionAutrePersonne() {
        statutInitial = StatutInscription.CONFIRMEE
        appartientAutre = true
    }

    @Given("une inscription déjà annulée appartenant au randonneur")
    fun inscriptionDejaAnnulee() {
        statutInitial = StatutInscription.ANNULEE
    }

    @When("le randonneur confirme l'annulation de son inscription")
    fun confirmerAnnulation() {
        executerAnnulation()
    }

    @When("le randonneur demande l'annulation de son inscription")
    fun demanderAnnulation() {
        executerAnnulation()
    }

    @When("le randonneur demande l'annulation de cette inscription")
    fun demanderAnnulationAutre() {
        executerAnnulation()
    }

    private fun executerAnnulation() {
        preparerDonnees()

        try {
            useCase.cancelRegistration(
                CancelRegistrationDto(
                    hikerId = membreId.toString(),
                    registrationId = inscription.id.toString()
                )
            )
        } catch (exception: IllegalArgumentException) {
            resultat.erreur = exception
            verifierAucuneModification()
        }
    }

    private fun ajouterMembre(
        id: UUID,
        adhesion: StatutAdhesion = StatutAdhesion.ACTIVE
    ) {
        randonneurs.save(
            Randonneur(
                id = id,
                courrielInitial = Courriel("$id@example.com"),
                nomInitial = "Membre Test",
                dateNaissance = LocalDate.of(1990, 1, 1),
                niveauInitial = NiveauHabilete.INTERMEDIAIRE,
                adhesionInitiale = adhesion,
                contactUrgenceInitial = ContactUrgence(
                    "Contact",
                    "6135550100",
                    "Parent"
                ),
                decharge = Decharge(maintenant.minusDays(10))
            )
        )
    }

    private fun ajouterInscription(
        idMembre: UUID,
        statut: StatutInscription,
        position: Int? = null
    ): Inscription {
        val nouvelle = Inscription(
            id = UUID.randomUUID(),
            randonneeId = randonneeId,
            randonneurId = idMembre,
            dateDemande = maintenant.minusHours(1)
                .plusMinutes((position ?: 0).toLong()),
            statutInitial = statut,
            positionInitiale = position,
            clock = clock
        )
        inscriptions.save(nouvelle)
        return nouvelle
    }

    private fun preparerDonnees() {
        ajouterMembre(membreId)
        ajouterMembre(autreMembreId)
        ajouterMembre(
            premierId,
            if (premiereAdhesionExpiree) {
                StatutAdhesion.EXPIREE
            } else {
                StatutAdhesion.ACTIVE
            }
        )
        ajouterMembre(deuxiemeId)
        ajouterMembre(troisiemeId)

        sentiers.save(
            Sentier(
                id = sentierId,
                identifiantCCN = "CCN-TEST",
                nom = "Sentier Test",
                difficulte = Difficulte.MODERE,
                randonneePermise = true,
                saisonsOuverture = setOf(Saison.AUTOMNE),
                derniereActualisation = maintenant,
                pointDepart = PointDepart("Départ", 45.5, -75.8),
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
            titre = "Randonnée Test",
            description = "Test d'annulation",
            sentierId = sentierId,
            organisateurId = UUID.randomUUID(),
            dateDebut = maintenant.plusDays(3),
            duree = 120,
            capacite = 1,
            dateLimite = if (etat.dateLimiteAtteinte) {
                maintenant
            } else {
                maintenant.plusDays(1)
            },
            statutInitial = etat.statut,
            clock = clock
        )
        randonnees.save(randonnee)

        inscription = ajouterInscription(
            idMembre = if (appartientAutre) autreMembreId else membreId,
            statut = statutInitial,
            position = if (
                statutInitial == StatutInscription.EN_ATTENTE
            ) 1 else null
        )

        if (statutInitial == StatutInscription.EN_ATTENTE) {
            ajouterInscription(
                autreMembreId,
                StatutInscription.CONFIRMEE
            )
            ajouterInscription(
                premierId,
                StatutInscription.EN_ATTENTE,
                2
            )
        } else if (avecAttente) {
            premiere = ajouterInscription(
                premierId,
                StatutInscription.EN_ATTENTE,
                1
            )
            deuxieme = ajouterInscription(
                deuxiemeId,
                StatutInscription.EN_ATTENTE,
                2
            )
            ajouterInscription(
                troisiemeId,
                StatutInscription.EN_ATTENTE,
                3
            )
        }
    }

    @Then("son inscription devient annulée et reste dans l'historique")
    fun annulationAvecHistorique() {
        verifierAnnulation()
        assertSame(inscription, inscriptions.findById(inscription.id))
    }

    @Then("son inscription devient annulée")
    fun verifierAnnulation() {
        assertNull(resultat.erreur)
        assertEquals(StatutInscription.ANNULEE, inscription.statut)
        assertNull(inscription.positionAttente)

        val changement = inscription.changementsStatut.single()
        assertEquals(statutInitial, changement.statutAvant)
        assertEquals(StatutInscription.ANNULEE, changement.statutApres)

        assertTrue(
            events.inscriptionsAnnulees.any {
                it.inscriptionId == inscription.id
            }
        )
    }

    @Then("une place devient disponible")
    fun verifierPlaceDisponible() {
        assertEquals(
            1,
            randonnee.capacite -
                inscriptions.countConfirmed(randonneeId)
        )
    }

    @Then("la randonnée redevient ouverte")
    fun verifierReouverture() {
        assertEquals(StatutRandonnee.OUVERTE, randonnee.statut)
        assertEquals(1, events.changementsStatut.size)
    }

    @Then("l'inscription de la première personne en attente devient confirmée")
    fun verifierPremierePromotion() {
        assertEquals(StatutInscription.CONFIRMEE, premiere.statut)
        assertNull(premiere.positionAttente)
        assertEquals(
            premiere.id,
            events.inscriptionsConfirmees.single().inscriptionId
        )
    }

    @Then("cette personne reçoit un courriel de confirmation")
    fun verifierCourrielPromotion() {
        val id = if (premiereAdhesionExpiree) deuxiemeId else premierId

        assertTrue(
            courriel.envoyes.any {
                it.destinataire == "$id@example.com" &&
                    it.message.objet == "Confirmation d'inscription"
            }
        )
    }

    @Then("les positions de la liste d'attente sont mises à jour")
    fun verifierPositions() {
        val attente = inscriptions.findWaiting(randonneeId)

        assertTrue(attente.isNotEmpty())

        attente.forEachIndexed { index, element ->
            assertEquals(index + 1, element.positionAttente)
        }

        assertTrue(events.positionsModifiees.isNotEmpty())
    }

    @Then("la randonnée reste complète")
    fun verifierToujoursComplete() {
        assertEquals(StatutRandonnee.COMPLETE, randonnee.statut)
        assertEquals(
            randonnee.capacite,
            inscriptions.countConfirmed(randonneeId)
        )
    }

    @Then("l'inscription de la première personne en attente est annulée")
    fun verifierRefusPremierePersonne() {
        assertEquals(StatutInscription.ANNULEE, premiere.statut)
        assertTrue(
            events.inscriptionsAnnulees.any {
                it.inscriptionId == premiere.id
            }
        )
    }

    @Then("cette personne est informée")
    fun verifierCourrielRefus() {
        assertTrue(
            courriel.envoyes.any {
                it.destinataire == "$premierId@example.com" &&
                    it.message.objet == "Annulation d'inscription"
            }
        )
    }

    @Then("l'inscription de la deuxième personne devient confirmée")
    fun verifierDeuxiemePromotion() {
        assertEquals(StatutInscription.CONFIRMEE, deuxieme.statut)
        assertEquals(
            deuxieme.id,
            events.inscriptionsConfirmees.single().inscriptionId
        )
    }

    @Then("le nombre de places disponibles reste inchangé")
    fun verifierPlacesInchangees() {
        assertEquals(1, inscriptions.countConfirmed(randonneeId))
        assertEquals(StatutRandonnee.COMPLETE, randonnee.statut)
        assertTrue(events.inscriptionsConfirmees.isEmpty())
        assertTrue(events.changementsStatut.isEmpty())
    }

    @Then("son inscription reste confirmée")
    fun verifierResteConfirmee() {
        assertEquals(StatutInscription.CONFIRMEE, inscription.statut)
    }

    @Then("cette inscription reste confirmée")
    fun verifierAutreResteConfirmee() {
        verifierResteConfirmee()
    }

    @Then("aucune inscription n'est modifiée")
    fun verifierAucuneModification() {
        assertEquals(statutInitial, inscription.statut)
        assertTrue(inscription.changementsStatut.isEmpty())
        assertTrue(events.inscriptionsAnnulees.isEmpty())
        assertTrue(events.inscriptionsConfirmees.isEmpty())
        assertTrue(events.positionsModifiees.isEmpty())
        assertTrue(events.changementsStatut.isEmpty())
        assertTrue(courriel.tentatives.isEmpty())
        assertEquals(etat.statut, randonnee.statut)
    }
}