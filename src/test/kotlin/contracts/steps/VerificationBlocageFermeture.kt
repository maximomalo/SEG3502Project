package contracts.steps

import application.dtos.queries.CancelRegistrationDto
import application.dtos.queries.RegisterForHikeDto
import application.usecases.implementation.CancelRegistrationImpl
import application.usecases.implementation.RegisterForHikeImpl
import domain.authentication.AuthFacade
import domain.hikers.*
import domain.hikes.*
import domain.notifications.NotificationFacade
import domain.registrations.*
import domain.trails.*
import org.junit.Assert.*
import stubs.*
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

class VerificationBlocageFermeture {
    fun verifier(
        randonnee: Randonnee,
        clock: Clock,
        annulation: Boolean
    ) {
        assertEquals(StatutRandonnee.FERMEE, randonnee.statut)

        val historiqueAvant = randonnee.changementsStatut
        val maintenant = ZonedDateTime.now(clock)
        val membreId = UUID.randomUUID()

        val randonneurs = RandonneurRepositoryStub()
        val randonnees = RandonneeRepositoryStub()
        val inscriptions = InscriptionRepositoryStub()
        val sentiers = SentierRepositoryStub()
        val courriel = ServiceCourrielStub()
        val events = EventPublisherStub()

        randonneurs.save(
            Randonneur(
                id = membreId,
                courrielInitial = Courriel("test@example.com"),
                nomInitial = "Membre Test",
                dateNaissance = LocalDate.of(1990, 1, 1),
                niveauInitial = NiveauHabilete.EXPERT,
                adhesionInitiale = StatutAdhesion.ACTIVE,
                contactUrgenceInitial = ContactUrgence(
                    "Contact", "6135550100", "Parent"
                ),
                decharge = Decharge(maintenant.minusDays(10))
            )
        )

        randonnees.save(randonnee)

        sentiers.save(
            Sentier(
                id = randonnee.sentierId,
                identifiantCCN = "CCN-TEST",
                nom = "Sentier Test",
                difficulte = Difficulte.FACILE,
                randonneePermise = true,
                saisonsOuverture = Saison.entries.toSet(),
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

        val facadeRandonneurs = RandonneurFacade(
            randonneurs,
            InvitationRepositoryStub(),
            RandonneurFactoryStub(),
            AuthFacade(
                CompteRepositoryStub(),
                ServiceHachageStub()
            ),
            events
        )

        val facade = InscriptionFacade(
            inscriptions,
            InscriptionFactoryStub(clock),
            facadeRandonneurs,
            RandonneeFacade(randonnees, events, clock),
            SentierFacade(sentiers),
            NotificationFacade(
                NotificationRepositoryStub(),
                NotificationFactoryStub(clock),
                courriel,
                inscriptions,
                randonneurs,
                events
            ),
            events,
            clock
        )

        if (annulation) {
            val inscription = Inscription(
                id = UUID.randomUUID(),
                randonneeId = randonnee.id,
                randonneurId = membreId,
                dateDemande = randonnee.dateLimite.minusHours(1),
                statutInitial = StatutInscription.CONFIRMEE,
                clock = clock
            )
            inscriptions.save(inscription)

            assertThrows(IllegalArgumentException::class.java) {
                CancelRegistrationImpl(facade).cancelRegistration(
                    CancelRegistrationDto(
                        hikerId = membreId.toString(),
                        registrationId = inscription.id.toString()
                    )
                )
            }

            assertEquals(
                StatutInscription.CONFIRMEE,
                inscription.statut
            )
            assertTrue(inscription.changementsStatut.isEmpty())
            assertEquals(1, inscriptions.countConfirmed(randonnee.id))
        } else {
            assertThrows(IllegalArgumentException::class.java) {
                RegisterForHikeImpl(facade).registerForHike(
                    RegisterForHikeDto(
                        hikerId = membreId.toString(),
                        hikeId = randonnee.id.toString()
                    )
                )
            }

            assertNull(
                inscriptions.findActive(randonnee.id, membreId)
            )
            assertEquals(0, inscriptions.countConfirmed(randonnee.id))
            assertTrue(inscriptions.findWaiting(randonnee.id).isEmpty())
        }

        assertEquals(StatutRandonnee.FERMEE, randonnee.statut)
        assertEquals(historiqueAvant, randonnee.changementsStatut)
        assertTrue(courriel.tentatives.isEmpty())
        assertTrue(events.inscriptionsConfirmees.isEmpty())
        assertTrue(events.inscriptionsEnAttente.isEmpty())
        assertTrue(events.inscriptionsAnnulees.isEmpty())
        assertTrue(events.changementsStatut.isEmpty())
    }
}
