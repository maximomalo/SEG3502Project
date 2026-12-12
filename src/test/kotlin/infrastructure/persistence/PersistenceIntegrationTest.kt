package infrastructure.persistence

import domain.authentication.Compte
import domain.authentication.CompteRepository
import domain.authentication.Role
import domain.hikers.*
import infrastructure.CairnApplication
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.junit4.SpringRunner
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

@RunWith(SpringRunner::class)
@SpringBootTest(
    classes = [CairnApplication::class],
    webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@Transactional
class PersistenceIntegrationTest {

    @Autowired
    private lateinit var randonneurs: RandonneurRepository

    @Autowired
    private lateinit var comptes: CompteRepository

    @Autowired
    private lateinit var invitations: InvitationRepository

    @Autowired
    private lateinit var factory: RandonneurFactory

    private fun nouveauRandonneur(): Randonneur {
        return factory.create(
            InscriptionCompte(
                courriel = Courriel("${UUID.randomUUID()}@example.com"),
                codeInvitation = "TEST",
                decharge = Decharge(
                    ZonedDateTime.now(
                        ZoneId.of("America/Toronto")
                    ).withNano(0)
                ),
                nom = "Membre Integration",
                dateNaissance = LocalDate.of(1990, 1, 1),
                niveau = NiveauHabilete.INTERMEDIAIRE,
                contactUrgence = ContactUrgence(
                    "Contact Test",
                    "6135550100",
                    "Parent"
                )
            )
        )
    }

    @Test
    fun sauvegarderProfilEtCertifications() {
        val membre = nouveauRandonneur()

        val certification = Certification(
            id = UUID.randomUUID(),
            numero = "CERT-${UUID.randomUUID()}",
            dateDelivrance = LocalDate.of(2026, 1, 1),
            dateExpiration = LocalDate.of(2027, 12, 31),
            niveauOrganisateur = NiveauHabilete.AVANCE
        )

        membre.ajouterCertification(certification)
        randonneurs.save(membre)

        val recharge = requireNotNull(
            randonneurs.findById(membre.id)
        )

        assertNotSame(membre, recharge)
        assertEquals(membre.id, recharge.id)
        assertEquals(membre.nom, recharge.nom)
        assertEquals(membre.courriel, recharge.courriel)
        assertEquals(membre.dateNaissance, recharge.dateNaissance)
        assertEquals(membre.niveau, recharge.niveau)
        assertEquals(membre.adhesion, recharge.adhesion)
        assertEquals(membre.contactUrgence, recharge.contactUrgence)
        assertEquals(
            membre.decharge.dateAcceptation.toInstant(),
            recharge.decharge.dateAcceptation.toInstant()
        )
        assertEquals(
            certification,
            recharge.certifications.single()
        )

        recharge.changerAdhesion(StatutAdhesion.SUSPENDUE)
        randonneurs.save(recharge)

        val modifie = requireNotNull(
            randonneurs.findByCourriel(membre.courriel)
        )

        assertEquals(StatutAdhesion.SUSPENDUE, modifie.adhesion)
        assertEquals(certification, modifie.certifications.single())
    }

    @Test
    fun sauvegarderCompteEtRoles() {
        val membre = nouveauRandonneur()
        randonneurs.save(membre)

        val compte = Compte(
            id = UUID.randomUUID(),
            randonneurId = membre.id,
            courriel = membre.courriel.valeur,
            motDePasseHash = "VALEUR-FICTIVE-POUR-LE-TEST",
            rolesInitiaux = setOf(Role.RANDONNEUR)
        )

        comptes.save(compte)

        val recharge = requireNotNull(
            comptes.findById(compte.id)
        )

        assertNotSame(compte, recharge)
        assertEquals(membre.id, recharge.randonneurId)
        assertEquals(compte.motDePasseHash, recharge.motDePasseHash)
        assertEquals(setOf(Role.RANDONNEUR), recharge.roles)
        assertTrue(recharge.actif)

        val ancienCourriel = recharge.courriel
        val nouveauCourriel = "${UUID.randomUUID()}@example.com"

        recharge.ajouterRole(Role.ORGANISATEUR)
        recharge.modifierCourriel(nouveauCourriel)
        comptes.save(recharge)

        assertNull(comptes.findByCourriel(ancienCourriel))

        val modifie = requireNotNull(
            comptes.findByCourriel(nouveauCourriel.uppercase())
        )

        assertEquals(compte.id, modifie.id)
        assertEquals(
            setOf(Role.RANDONNEUR, Role.ORGANISATEUR),
            modifie.roles
        )
        assertEquals(
            compte.id,
            comptes.findByRandonneurId(membre.id)?.id
        )
    }

    @Test
    fun conserverUtilisationInvitation() {
        val code = "INV-${UUID.randomUUID()}"

        assertNull(invitations.findByCode(code))

        invitations.save(CodeInvitation(code))

        val invitation = requireNotNull(
            invitations.findByCode(code)
        )
        assertFalse(invitation.utilise)

        invitation.marquerUtilise()
        invitations.save(invitation)

        assertTrue(
            requireNotNull(invitations.findByCode(code)).utilise
        )

        invitations.save(CodeInvitation(code))

        assertTrue(
            requireNotNull(invitations.findByCode(code)).utilise
        )
    }
}
