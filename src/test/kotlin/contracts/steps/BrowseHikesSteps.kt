package contracts.steps

import application.dtos.queries.BrowseHikesDto
import application.dtos.queries.ViewHikeDetailsDto
import application.usecases.implementation.BrowseHikesImpl
import domain.authentication.AuthFacade
import domain.hikers.*
import domain.hikes.*
import domain.registrations.Inscription
import domain.registrations.StatutInscription
import domain.trails.*
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then
import org.junit.Assert.*
import stubs.*
import java.time.*
import java.util.UUID

class BrowseHikesSteps {
    private val maintenant = ZonedDateTime.parse(
        "2026-10-16T12:00:00-04:00[America/Toronto]"
    )

    private val organisateurId = UUID.randomUUID()
    private val membreId = UUID.randomUUID()
    private val facileId = UUID.randomUUID()
    private val modereId = UUID.randomUUID()
    private val difficileId = UUID.randomUUID()

    private val membres = RandonneurRepositoryStub()
    private val randonnees = RandonneeRepositoryStub()
    private val sentiers = SentierRepositoryStub()
    private val inscriptions = InscriptionRepositoryStub()
    private val events = EventPublisherStub()

    private val useCase = BrowseHikesImpl(
        RandonneeFacade(
            repository = randonnees,
            eventPublisher = events,
            randonneurs = RandonneurFacade(
                membres,
                InvitationRepositoryStub(),
                RandonneurFactoryStub(),
                AuthFacade(
                    CompteRepositoryStub(),
                    ServiceHachageStub()
                ),
                events
            ),
            sentiers = SentierFacade(sentiers),
            inscriptionsLecture = inscriptions
        )
    )

    private lateinit var facile: Randonnee
    private lateinit var moderee: Randonnee
    private lateinit var difficile: Randonnee
    private lateinit var complete: Randonnee

    private var prepare = false
    private var selectionId = UUID.randomUUID()
    private var resultats = emptyList<FicheRandonnee>()
    private var details: FicheRandonnee? = null
    private var erreur: IllegalArgumentException? = null

    private fun ajouterMembre(id: UUID, nom: String) {
        membres.save(
            Randonneur(
                id = id,
                courrielInitial = Courriel("$id@example.com"),
                nomInitial = nom,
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

    private fun ajouterSentier(
        id: UUID,
        difficulte: Difficulte
    ) {
        sentiers.save(
            Sentier(
                id = id,
                identifiantCCN = "CCN-$id",
                nom = "Sentier $difficulte",
                difficulte = difficulte,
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
    }

    private fun ajouterRandonnee(
        sentierId: UUID,
        jours: Long,
        statut: StatutRandonnee,
        capacite: Int = 5
    ): Randonnee {
        val randonnee = Randonnee(
            id = UUID.randomUUID(),
            titre = "Randonnée $jours",
            description = "Description $jours",
            sentierId = sentierId,
            organisateurId = organisateurId,
            dateDebut = maintenant.plusDays(jours),
            duree = 120,
            capacite = capacite,
            dateLimite = maintenant.plusDays(jours).minusHours(1),
            statutInitial = statut
        )

        randonnees.save(randonnee)
        return randonnee
    }

    private fun ajouterParticipant(randonnee: Randonnee) {
        inscriptions.save(
            Inscription(
                id = UUID.randomUUID(),
                randonneeId = randonnee.id,
                randonneurId = UUID.randomUUID(),
                dateDemande = maintenant.minusDays(1),
                statutInitial = StatutInscription.CONFIRMEE
            )
        )
    }

    private fun preparer() {
        if (prepare) {
            return
        }
        prepare = true

        ajouterMembre(organisateurId, "Organisateur Test")
        ajouterMembre(membreId, "Membre Test")

        ajouterSentier(facileId, Difficulte.FACILE)
        ajouterSentier(modereId, Difficulte.MODERE)
        ajouterSentier(difficileId, Difficulte.DIFFICILE)

        facile = ajouterRandonnee(
            facileId, 3, StatutRandonnee.OUVERTE
        )
        moderee = ajouterRandonnee(
            modereId, 1, StatutRandonnee.OUVERTE
        )
        difficile = ajouterRandonnee(
            difficileId, 2, StatutRandonnee.OUVERTE
        )
        complete = ajouterRandonnee(
            modereId, 4, StatutRandonnee.COMPLETE, 2
        )

        ajouterRandonnee(facileId, 5, StatutRandonnee.FERMEE)
        ajouterRandonnee(facileId, 6, StatutRandonnee.ANNULEE)

        ajouterParticipant(facile)
        ajouterParticipant(complete)
        ajouterParticipant(complete)
    }

    @Given("des randonnées ouvertes, complètes, fermées et annulées")
    fun tousLesStatuts() {
        preparer()
    }

    @Given("des randonnées ouvertes sur plusieurs sentiers")
    fun plusieursSentiers() {
        preparer()
    }

    @Given("des randonnées ouvertes à différentes dates")
    fun plusieursDates() {
        preparer()
    }

    @Given("des randonnées ouvertes de différentes difficultés")
    fun plusieursDifficultes() {
        preparer()
    }

    @Given("un randonneur connecté dont le niveau est intermédiaire")
    fun membreIntermediaire() {
        preparer()
    }

    @Given("aucune randonnée correspondant aux critères")
    fun aucunResultatDisponible() {
        preparer()
    }

    private fun rechercher(request: BrowseHikesDto) {
        resultats = useCase.browseHikes(request)
        verifierLectureSeule()
    }

    @When("un visiteur consulte la liste sans filtre")
    fun consulterListe() {
        rechercher(BrowseHikesDto())
    }

    @When("un visiteur recherche les randonnées d'un sentier")
    fun filtrerSentier() {
        rechercher(
            BrowseHikesDto(trailId = facileId.toString())
        )
    }

    @When("un visiteur recherche les randonnées pour une date précise")
    fun filtrerDate() {
        rechercher(
            BrowseHikesDto(
                date = maintenant.plusDays(2).toLocalDate()
            )
        )
    }

    @When("un visiteur recherche une difficulté précise")
    fun filtrerDifficulte() {
        rechercher(BrowseHikesDto(difficulty = "modéré"))
    }

    @When("il demande les randonnées correspondant à son niveau")
    fun filtrerNiveau() {
        rechercher(
            BrowseHikesDto(
                hikerId = membreId.toString(),
                matchSkillLevel = true
            )
        )
    }

    @When("un visiteur lance la recherche")
    fun rechercheSansResultat() {
        rechercher(
            BrowseHikesDto(
                date = maintenant.plusYears(1).toLocalDate()
            )
        )
    }

    @Then("seules les randonnées ouvertes et complètes sont affichées")
    fun verifierVisibles() {
        assertEquals(
            setOf(facile.id, moderee.id, difficile.id, complete.id),
            resultats.map { it.id }.toSet()
        )
        assertEquals(4, resultats.size)
    }

    @Then("elles sont triées par date croissante")
    fun verifierOrdre() {
        assertEquals(
            listOf(moderee.id, difficile.id, facile.id, complete.id),
            resultats.map { it.id }
        )
    }

    @Then("seules les randonnées ouvertes ou complètes de ce sentier sont affichées")
    fun verifierSentier() {
        assertEquals(listOf(facile.id), resultats.map { it.id })
    }

    @Then("seules les randonnées ouvertes ou complètes de cette date sont affichées")
    fun verifierDate() {
        assertEquals(listOf(difficile.id), resultats.map { it.id })
    }

    @Then("seules les randonnées ouvertes ou complètes de cette difficulté sont affichées")
    fun verifierDifficulte() {
        assertEquals(
            listOf(moderee.id, complete.id),
            resultats.map { it.id }
        )
    }

    @Then("seules les randonnées ouvertes ou complètes de difficulté modérée sont affichées")
    fun verifierNiveau() {
        verifierDifficulte()
    }

    @Then("une liste vide est affichée")
    fun verifierListeVide() {
        assertTrue(resultats.isEmpty())
    }

    @Given("une randonnée présente dans les résultats de recherche")
    fun selectionDisponible() {
        preparer()
        val liste = useCase.browseHikes(BrowseHikesDto())
        assertTrue(liste.any { it.id == facile.id })
        selectionId = facile.id
    }

    @Given("une randonnée complète présente dans les résultats")
    fun selectionComplete() {
        preparer()
        val liste = useCase.browseHikes(BrowseHikesDto())
        assertTrue(liste.any { it.id == complete.id })
        selectionId = complete.id
    }

    @Given("un identifiant ne correspondant à aucune randonnée")
    fun selectionInexistante() {
        preparer()
        selectionId = UUID.randomUUID()
        assertNull(randonnees.findById(selectionId))
    }

    private fun consulterDetails() {
        try {
            details = useCase.viewHikeDetails(
                ViewHikeDetailsDto(selectionId.toString())
            )
        } catch (exception: IllegalArgumentException) {
            erreur = exception
        }

        verifierLectureSeule()
    }

    @When("un visiteur sélectionne cette randonnée")
    fun selectionner() {
        consulterDetails()
    }

    @When("un visiteur demande les détails avec cet identifiant")
    fun demanderDetailsInexistants() {
        consulterDetails()
    }

    @Then("les détails de la randonnée sont affichés")
    fun verifierDetails() {
        assertNull(erreur)
        val fiche = requireNotNull(details)
        val originale = requireNotNull(
            randonnees.findById(selectionId)
        )

        assertEquals(originale.id, fiche.id)
        assertEquals(originale.titre, fiche.titre)
        assertEquals(originale.description, fiche.description)
        assertEquals(originale.dateDebut, fiche.dateDebut)
        assertEquals(originale.dateLimite, fiche.dateLimite)
        assertEquals(originale.duree, fiche.duree)
        assertEquals(originale.capacite, fiche.capacite)
        assertEquals(originale.sentierId, fiche.sentierId)
        assertEquals(originale.statut, fiche.statut)
    }

    @Then("son organisateur est affiché")
    fun verifierOrganisateur() {
        val fiche = requireNotNull(details)
        assertEquals(organisateurId, fiche.organisateurId)
        assertEquals("Organisateur Test", fiche.nomOrganisateur)
    }

    @Then("le nombre de places restantes est affiché")
    fun verifierPlaces() {
        assertEquals(4, requireNotNull(details).placesDisponibles)
    }

    @Then("le nombre de places restantes est zéro")
    fun verifierAucunePlace() {
        assertEquals(0, requireNotNull(details).placesDisponibles)
    }

    @Then("le système indique que la randonnée est introuvable")
    fun verifierIntrouvable() {
        assertNotNull(erreur)
        assertNull(details)
        assertTrue(
            erreur?.message.orEmpty().contains(
                "introuvable",
                ignoreCase = true
            )
        )
    }

    private fun verifierLectureSeule() {
        assertEquals(6, randonnees.nombreSauvegardes)
        assertTrue(events.randonneesCreees.isEmpty())
        assertTrue(events.randonneesAnnulees.isEmpty())
        assertTrue(events.changementsStatut.isEmpty())
    }
}