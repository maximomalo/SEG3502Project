package contracts.steps

import application.dtos.queries.AddOrganizerCertificationDto
import application.dtos.queries.UpdateHikerProfileDto
import application.dtos.queries.UpdateMembershipDto
import application.usecases.implementation.UpdateHikerImpl
import domain.authentication.AuthFacade
import domain.authentication.Compte
import domain.authentication.Role
import domain.hikers.*
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then
import org.junit.Assert.*
import stubs.*
import java.time.*
import java.util.UUID

class UpdateHikerSteps(
    private val resultat: ResultatCommandeScenario,
    private val acteur: EtatActeurScenario
) {
    private val clock = Clock.fixed(
        Instant.parse("2026-10-16T16:00:00Z"),
        ZoneId.of("America/Toronto")
    )

    private val maintenant = ZonedDateTime.now(clock)
    private val membres = RandonneurRepositoryStub()
    private val comptes = CompteRepositoryStub()
    private val events = EventPublisherStub()

    private val membre = Randonneur(
        id = UUID.randomUUID(),
        courrielInitial = Courriel("ancien@example.com"),
        nomInitial = "Ancien Nom",
        dateNaissance = LocalDate.of(1990, 1, 1),
        niveauInitial = NiveauHabilete.DEBUTANT,
        adhesionInitiale = StatutAdhesion.EXPIREE,
        contactUrgenceInitial = ContactUrgence(
            "Contact", "6135550100", "Parent"
        ),
        decharge = Decharge(maintenant.minusDays(10))
    )

    private val compteMembre = Compte(
        id = UUID.randomUUID(),
        randonneurId = membre.id,
        courriel = "ancien@example.com",
        motDePasseHash = "TEST-HASH",
        rolesInitiaux = setOf(Role.RANDONNEUR)
    )

    private val compteAdmin = Compte(
        id = UUID.randomUUID(),
        randonneurId = UUID.randomUUID(),
        courriel = "admin@example.com",
        motDePasseHash = "TEST-HASH",
        rolesInitiaux = setOf(Role.ADMINISTRATEUR)
    )

    private val compteAutre = Compte(
        id = UUID.randomUUID(),
        randonneurId = UUID.randomUUID(),
        courriel = "autre@example.com",
        motDePasseHash = "TEST-HASH",
        rolesInitiaux = setOf(Role.RANDONNEUR)
    )

    private var actorId = compteMembre.id
    private var statutDemande = ""

    private val useCase = UpdateHikerImpl(
        RandonneurFacade(
            membres,
            InvitationRepositoryStub(),
            RandonneurFactoryStub(),
            AuthFacade(comptes, ServiceHachageStub()),
            events,
            clock
        )
    )

    init {
        membres.save(membre)
        comptes.save(compteMembre)
        comptes.save(compteAdmin)
        comptes.save(compteAutre)
    }

    @Given("un administrateur connecté")
    fun administrateur() {
        actorId = compteAdmin.id
        acteur.administrateur = true
    }

    @Given("un randonneur connecté qui n'est pas administrateur")
    fun nonAdministrateur() {
        actorId = compteMembre.id
    }

    @Given("un utilisateur connecté autorisé à modifier le profil")
    fun utilisateurAutorise() {
        actorId = compteMembre.id
    }

    @Given("un randonneur existant")
    fun randonneurExistant() {
        assertNotNull(membres.findById(membre.id))
    }

    private fun executer(action: () -> Unit) {
        resultat.erreur = null

        try {
            action()
        } catch (exception: IllegalArgumentException) {
            resultat.erreur = exception
        }
    }

    private fun modifierProfil(
        email: String = "nouveau@example.com"
    ) {
        executer {
            useCase.updateProfile(
                UpdateHikerProfileDto(
                    actorId = actorId.toString(),
                    hikerId = membre.id.toString(),
                    firstName = "Nouveau",
                    lastName = "Nom",
                    email = email,
                    skillLevel = "intermédiaire"
                )
            )
        }
    }

    @When("il soumet des informations personnelles valides pour son propre profil")
    fun modifierSonProfil() {
        modifierProfil()
    }

    @When("il soumet des informations personnelles valides pour un randonneur")
    fun modifierCommeAdmin() {
        modifierProfil()
    }

    @When("il demande de modifier le profil d'une autre personne")
    fun modifierAutreProfil() {
        actorId = compteAutre.id
        modifierProfil()
    }

    @When("il soumet une adresse courriel invalide")
    fun courrielInvalide() {
        modifierProfil("courriel-invalide")
    }

    @Then("les informations sont enregistrées")
    fun verifierProfilModifie() {
        assertNull(resultat.erreur)
        assertEquals("Nouveau Nom", membre.nom)
        assertEquals("nouveau@example.com", membre.courriel.valeur)
        assertEquals(NiveauHabilete.INTERMEDIAIRE, membre.niveau)

        assertEquals(
            "nouveau@example.com",
            compteMembre.courriel
        )
        assertNull(comptes.findByCourriel("ancien@example.com"))
        assertSame(
            compteMembre,
            comptes.findByCourriel("nouveau@example.com")
        )

        assertEquals(1, events.profilsModifies.size)
        assertEquals(
            membre.id,
            events.profilsModifies.single().randonneurId
        )
    }

    @Then("le profil reste inchangé")
    fun verifierProfilInchange() {
        assertEquals("Ancien Nom", membre.nom)
        assertEquals("ancien@example.com", membre.courriel.valeur)
        assertEquals(NiveauHabilete.DEBUTANT, membre.niveau)
        assertEquals("ancien@example.com", compteMembre.courriel)
        assertTrue(events.profilsModifies.isEmpty())
    }

    @Then("des erreurs sont affichées")
    fun verifierErreurs() {
        assertNotNull(resultat.erreur)
    }

    @When("l'administrateur demande le statut {string}")
    fun demanderStatut(statut: String) {
        statutDemande = statut

        executer {
            useCase.updateMembership(
                UpdateMembershipDto(
                    actorId = actorId.toString(),
                    hikerId = membre.id.toString(),
                    membershipStatus = statut
                )
            )
        }
    }

    @Then("le statut de l'adhésion devient {string}")
    fun verifierStatut(statut: String) {
        assertNull(resultat.erreur)
        assertEquals(statutDemande, statut)

        val attendu = when (statut) {
            "active" -> StatutAdhesion.ACTIVE
            "expirée" -> StatutAdhesion.EXPIREE
            "suspendue" -> StatutAdhesion.SUSPENDUE
            else -> error("Statut inattendu dans le scénario.")
        }

        assertEquals(attendu, membre.adhesion)

        if (attendu == StatutAdhesion.EXPIREE) {
            assertTrue(events.adhesionsModifiees.isEmpty())
        } else {
            val evenement = events.adhesionsModifiees.single()
            assertEquals(membre.id, evenement.randonneurId)
            assertEquals(
                StatutAdhesion.EXPIREE,
                evenement.ancienStatut
            )
            assertEquals(attendu, evenement.nouveauStatut)
        }
    }

    @When("il demande de changer le statut de son adhésion")
    fun changementNonAutorise() {
        demanderStatut("active")
    }

    @When("il demande un statut d'adhésion inconnu")
    fun statutInconnu() {
        demanderStatut("inconnu")
    }

    @Then("son adhésion reste inchangée")
    fun adhesionPersonnelleInchangee() {
        verifierAdhesionInchangee()
    }

    @Then("l'adhésion reste inchangée")
    fun verifierAdhesionInchangee() {
        assertEquals(StatutAdhesion.EXPIREE, membre.adhesion)
        assertTrue(events.adhesionsModifiees.isEmpty())
    }

    private fun ajouterCertification(
        dateDelivrance: LocalDate,
        dateExpiration: LocalDate
    ) {
        executer {
            useCase.addOrganizerCertification(
                AddOrganizerCertificationDto(
                    actorId = actorId.toString(),
                    hikerId = membre.id.toString(),
                    certificationNumber = "CERT-001",
                    issueDate = dateDelivrance,
                    expirationDate = dateExpiration,
                    organizerLevel = "avancé"
                )
            )
        }
    }

    @When("l'administrateur ajoute une certification valide avec son numéro, ses dates et le niveau d'organisateur")
    fun certificationValide() {
        ajouterCertification(
            maintenant.toLocalDate().minusDays(1),
            maintenant.toLocalDate().plusYears(1)
        )
    }

    @When("il demande d'ajouter une certification")
    fun certificationNonAutorisee() {
        ajouterCertification(
            maintenant.toLocalDate().minusDays(1),
            maintenant.toLocalDate().plusYears(1)
        )
    }

    @When("il ajoute une certification dont l'expiration précède la délivrance")
    fun certificationIncoherente() {
        ajouterCertification(
            maintenant.toLocalDate(),
            maintenant.toLocalDate().minusDays(1)
        )
    }

    @Then("la certification et le niveau sont enregistrés")
    fun verifierCertification() {
        assertNull(resultat.erreur)

        val certification = membre.certifications.single()

        assertEquals("CERT-001", certification.numero)
        assertEquals(
            NiveauHabilete.AVANCE,
            certification.niveauOrganisateur
        )
        assertEquals(
            maintenant.toLocalDate().minusDays(1),
            certification.dateDelivrance
        )
        assertEquals(
            maintenant.toLocalDate().plusYears(1),
            certification.dateExpiration
        )

        val evenement = events.certificationsAjoutees.single()
        assertEquals(membre.id, evenement.randonneurId)
        assertEquals(certification.id, evenement.certificationId)
    }

    @Then("le randonneur obtient le rôle d'organisateur")
    fun verifierRoleOrganisateur() {
        assertTrue(Role.ORGANISATEUR in compteMembre.roles)
    }

    @Then("aucune certification n'est ajoutée")
    fun aucuneCertification() {
        assertTrue(membre.certifications.isEmpty())
        assertTrue(events.certificationsAjoutees.isEmpty())
    }

    @Then("ses rôles restent inchangés")
    fun verifierRolesInchanges() {
        assertEquals(setOf(Role.RANDONNEUR), compteMembre.roles)
    }

    @Then("les rôles du randonneur restent inchangés")
    fun verifierRolesRandonneur() {
        verifierRolesInchanges()
    }
}