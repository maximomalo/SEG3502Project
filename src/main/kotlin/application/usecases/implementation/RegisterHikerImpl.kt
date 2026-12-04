package application.usecases.implementation

import application.dtos.queries.RegisterHikerDto
import application.usecases.RegisterHiker
import domain.hikers.ContactUrgence
import domain.hikers.Courriel
import domain.hikers.Decharge
import domain.hikers.InscriptionCompte
import domain.hikers.NiveauHabilete
import domain.hikers.RandonneurFacade
import java.text.Normalizer
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class RegisterHikerImpl(
    private val facade: RandonneurFacade,
    private val clock: Clock = Clock.system(
        ZoneId.of("America/Toronto")
    )
) : RegisterHiker {

    override fun registerHiker(request: RegisterHikerDto) {
        require(request.waiverAccepted) {
            "La décharge de responsabilité doit être acceptée."
        }

        require(request.firstName.isNotBlank()) {
            "Le prénom est obligatoire."
        }

        require(request.lastName.isNotBlank()) {
            "Le nom est obligatoire."
        }

        val niveauNormalise = Normalizer.normalize(
            request.skillLevel.trim(),
            Normalizer.Form.NFD
        ).replace(Regex("\\p{M}+"), "")
            .uppercase(Locale.ROOT)

        val niveau = NiveauHabilete.entries.find {
            it.name == niveauNormalise
        }

        requireNotNull(niveau) {
            "Niveau invalide : débutant, intermédiaire, avancé ou expert attendu."
        }

        val donnees = InscriptionCompte(
            courriel = Courriel(
                request.email.trim().lowercase(Locale.ROOT)
            ),
            codeInvitation = request.invitationCode.trim(),
            decharge = Decharge(
                dateAcceptation = ZonedDateTime.now(clock),
                nomTuteur = request.guardianName
            ),
            nom = "${request.firstName.trim()} ${request.lastName.trim()}",
            dateNaissance = request.birthDate,
            niveau = niveau,
            contactUrgence = ContactUrgence(
                nom = request.emergencyContactName,
                telephone = request.emergencyContactPhone,
                lien = request.emergencyContactRelationship
            )
        )

        facade.enregistrer(donnees, request.password)
    }
}
