package domain.hikers

import domain.authentication.AuthFacade
import domain.trails.Difficulte
import org.junit.Assert.*
import org.junit.Test
import stubs.*
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

class AdmissibiliteTest {
    private val repository = RandonneurRepositoryStub()

    private val facade = RandonneurFacade(
        repository,
        InvitationRepositoryStub(),
        RandonneurFactoryStub(),
        AuthFacade(
            CompteRepositoryStub(),
            ServiceHachageStub()
        ),
        EventPublisherStub()
    )

    private fun creerRandonneur(
        niveau: NiveauHabilete,
        adhesion: StatutAdhesion
    ): Randonneur {
        val randonneur = Randonneur(
            id = UUID.randomUUID(),
            courrielInitial = Courriel("test@example.com"),
            nomInitial = "Membre Test",
            dateNaissance = LocalDate.of(1990, 1, 1),
            niveauInitial = niveau,
            adhesionInitiale = adhesion,
            contactUrgenceInitial = ContactUrgence(
                "Contact",
                "6135550100",
                "Parent"
            ),
            decharge = Decharge(
                ZonedDateTime.parse("2026-10-16T12:00:00-04:00")
            )
        )

        repository.save(randonneur)
        return randonneur
    }

    @Test
    fun respecterLesNiveauxAutorises() {
        val niveauxPermis = mapOf(
            NiveauHabilete.DEBUTANT to setOf(1, 2),
            NiveauHabilete.INTERMEDIAIRE to setOf(1, 2, 3),
            NiveauHabilete.AVANCE to setOf(1, 2, 3, 4),
            NiveauHabilete.EXPERT to setOf(1, 2, 3, 4)
        )

        for ((niveau, difficultesPermises) in niveauxPermis) {
            val randonneur = creerRandonneur(
                niveau,
                StatutAdhesion.ACTIVE
            )

            for (difficulte in Difficulte.entries) {
                assertEquals(
                    "$niveau face à $difficulte",
                    difficulte.rang in difficultesPermises,
                    facade.estAdmissible(
                        randonneur.id,
                        difficulte.rang
                    )
                )
            }
        }
    }

    @Test
    fun refuserLesAdhesionsInactives() {
        for (adhesion in listOf(
            StatutAdhesion.EXPIREE,
            StatutAdhesion.SUSPENDUE
        )) {
            val randonneur = creerRandonneur(
                NiveauHabilete.EXPERT,
                adhesion
            )

            for (difficulte in Difficulte.entries) {
                assertFalse(
                    facade.estAdmissible(
                        randonneur.id,
                        difficulte.rang
                    )
                )
            }
        }
    }

    @Test
    fun refuserUnRandonneurInexistant() {
        assertFalse(
            facade.estAdmissible(UUID.randomUUID(), 1)
        )
    }
}
