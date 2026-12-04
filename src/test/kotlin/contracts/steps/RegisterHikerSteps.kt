package contracts.steps

import application.dtos.queries.RegisterHikerDto
import application.usecases.implementation.RegisterHikerImpl
import domain.authentication.AuthFacade
import domain.authentication.Compte
import domain.authentication.Role
import domain.hikers.*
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

class RegisterHikerSteps {
    private val clock = Clock.fixed(
        Instant.parse("2026-10-16T16:00:00Z"),
        ZoneId.of("America/Toronto")
    )

    private val randonneurs = RandonneurRepositoryStub()
    private val invitations = InvitationRepositoryStub()
    private val comptes = CompteRepositoryStub()
    private val events = EventPublisherStub()
    private val factory = RandonneurFactoryStub()

    private val auth = AuthFacade(
        comptes,
        ServiceHachageStub()
    )

    private val facade = RandonneurFacade(
        randonneurs,
        invitations,
        factory,
        auth,
        events
    )

    private val useCase = RegisterHikerImpl(facade, clock)

    private var dateNaissance = LocalDate.of(2000, 1, 1)
    private var code = "INVITATION-TEST"
    private val email = "max@example.com"
    private var dechargeAcceptee = true
    private var nomTuteur: String? = null

    private var erreur: IllegalArgumentException? = null
    private var profilAvant: Randonneur? = null
    private var compteAvant: Compte? = null

    init {
        invitations.save(CodeInvitation(code))
    }

    @Given("un membre âgé de 18 ans ou plus")
    fun adulte() {
        dateNaissance = LocalDate.of(2000, 1, 1)
    }

    @Given("un membre âgé de moins de 18 ans")
    fun mineur() {
        dateNaissance = LocalDate.of(2010, 1, 1)
    }

    @Given("un code d'invitation valide et inutilisé")
    fun codeDisponible() {
        code = "INVITATION-TEST"
        invitations.save(CodeInvitation(code))
    }

    @Given("une adresse courriel non associée à un compte")
    fun courrielDisponible() {
        assertNull(comptes.findByCourriel(email))
        assertNull(randonneurs.findByCourriel(Courriel(email)))
    }

    @Given("des informations personnelles valides")
    fun informationsValides() {
        // Les données valides sont préparées dans les champs du scénario.
    }

    @Given("un formulaire autrement valide")
    fun formulaireValide() {
        // Le formulaire utilise les valeurs valides préparées par défaut.
    }

    @Given("une décharge acceptée par le membre")
    fun dechargeAdulte() {
        dechargeAcceptee = true
    }

    @Given("une décharge acceptée par son tuteur")
    fun dechargeTuteur() {
        dechargeAcceptee = true
    }

    @Given("le nom du tuteur est fourni")
    fun tuteurFourni() {
        nomTuteur = "Parent Test"
    }

    @Given("un code d'invitation invalide")
    fun codeInvalide() {
        code = "CODE-INEXISTANT"
    }

    @Given("un code d'invitation déjà utilisé")
    fun codeUtilise() {
        val invitation = CodeInvitation(code)
        invitation.marquerUtilise()
        invitations.save(invitation)
    }

    @Given("une adresse courriel déjà associée à un compte")
    fun courrielDejaUtilise() {
        val donnees = InscriptionCompte(
            courriel = Courriel(email),
            codeInvitation = code,
            decharge = Decharge(ZonedDateTime.now(clock)),
            nom = "Ancien Membre",
            dateNaissance = LocalDate.of(1990, 1, 1),
            niveau = NiveauHabilete.DEBUTANT,
            contactUrgence = ContactUrgence(
                "Contact Test",
                "6135550100",
                "Parent"
            )
        )

        val profil = factory.create(donnees)
        randonneurs.save(profil)
        auth.creerCompte(profil.id, email, "mot-de-passe-test")
    }

    @Given("un formulaire dont la décharge n'est pas acceptée")
    fun dechargeRefusee() {
        dechargeAcceptee = false
    }

    @Given("un formulaire sans nom de tuteur")
    fun sansTuteur() {
        nomTuteur = null
    }

    @When("le membre soumet son formulaire")
    fun soumettre() {
        profilAvant = randonneurs.findByCourriel(Courriel(email))
        compteAvant = comptes.findByCourriel(email)

        val request = RegisterHikerDto(
            invitationCode = code,
            email = email,
            password = "mot-de-passe-test",
            firstName = "Max",
            lastName = "Test",
            birthDate = dateNaissance,
            skillLevel = "débutant",
            waiverAccepted = dechargeAcceptee,
            guardianName = nomTuteur,
            emergencyContactName = "Contact Test",
            emergencyContactPhone = "6135550100",
            emergencyContactRelationship = "Parent"
        )

        try {
            useCase.registerHiker(request)
        } catch (exception: IllegalArgumentException) {
            erreur = exception
        }
    }

    @Then("son compte est créé avec une adhésion active")
    fun compteCree() {
        assertNull(erreur)

        val profil = requireNotNull(
            randonneurs.findByCourriel(Courriel(email))
        )
        val compte = requireNotNull(comptes.findByCourriel(email))

        assertEquals(StatutAdhesion.ACTIVE, profil.adhesion)
        assertEquals(profil.id, compte.randonneurId)
        assertTrue(compte.actif)
        assertTrue(compte.roles.contains(Role.RANDONNEUR))
        assertEquals(1, events.randonneursCrees.size)
        assertEquals(profil.id, events.randonneursCrees.single().randonneurId)
    }

    @Then("le code d'invitation devient utilisé")
    fun invitationConsommee() {
        assertTrue(requireNotNull(invitations.findByCode(code)).utilise)
        assertEquals(1, events.invitationsUtilisees.size)
        assertEquals(code, events.invitationsUtilisees.single().code)
    }

    @Then("le nom du tuteur est enregistré")
    fun verifierTuteur() {
        val profil = requireNotNull(
            randonneurs.findByCourriel(Courriel(email))
        )
        assertEquals(nomTuteur, profil.decharge.nomTuteur)
    }

    @Then("aucun compte n'est créé")
    fun aucunCompte() {
        verifierAucuneCreation()
    }

    @Then("aucun nouveau compte n'est créé")
    fun aucunNouveauCompte() {
        verifierAucuneCreation()
    }

    private fun verifierAucuneCreation() {
        assertNotNull(erreur)
        assertSame(compteAvant, comptes.findByCourriel(email))
        assertSame(
            profilAvant,
            randonneurs.findByCourriel(Courriel(email))
        )
        assertTrue(events.randonneursCrees.isEmpty())
        assertTrue(events.invitationsUtilisees.isEmpty())
    }

    @Then("le code d'invitation reste inutilisé")
    fun invitationNonConsommee() {
        assertFalse(requireNotNull(invitations.findByCode(code)).utilise)
    }

    @Then("une erreur concernant le code est affichée")
    fun erreurCode() {
        verifierErreur("code")
    }

    @Then("une erreur concernant le courriel est affichée")
    fun erreurCourriel() {
        verifierErreur("courriel")
    }

    @Then("une erreur concernant la décharge est affichée")
    fun erreurDecharge() {
        verifierErreur("décharge")
    }

    @Then("une erreur concernant le tuteur est affichée")
    fun erreurTuteur() {
        verifierErreur("tuteur")
    }

    private fun verifierErreur(texte: String) {
        val exception = requireNotNull(erreur) {
            "Une erreur était attendue."
        }
        assertTrue(
            exception.message.orEmpty().contains(texte, ignoreCase = true)
        )
    }
}