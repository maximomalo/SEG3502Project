package application.usecases.implementation

import application.dtos.queries.UpdateHikerProfileDto
import application.dtos.queries.UpdateMembershipDto
import application.dtos.queries.AddOrganizerCertificationDto
import application.usecases.UpdateHiker
import domain.hikers.Certification
import domain.hikers.Courriel
import domain.hikers.NiveauHabilete
import domain.hikers.ProfilModifie
import domain.hikers.RandonneurFacade
import domain.hikers.StatutAdhesion
import java.text.Normalizer
import java.util.Locale
import java.util.UUID

class UpdateHikerImpl(
    private val facade: RandonneurFacade
) : UpdateHiker {

    override fun updateProfile(request: UpdateHikerProfileDto) {
        val actorId = UUID.fromString(request.actorId)
        val hikerId = UUID.fromString(request.hikerId)

        val profilActuel = facade.obtenirPourModification(
            actorId,
            hikerId
        )

        require(request.firstName.isNotBlank()) {
            "Le prénom est obligatoire."
        }

        require(request.lastName.isNotBlank()) {
            "Le nom est obligatoire."
        }

        val changements = ProfilModifie(
            nom = "${request.firstName.trim()} ${request.lastName.trim()}",
            courriel = Courriel(
                request.email.trim().lowercase(Locale.ROOT)
            ),
            niveau = lireNiveau(request.skillLevel),
            contactUrgence = profilActuel.contactUrgence
        )

        facade.modifier(
            actorId = actorId,
            id = hikerId,
            changements = changements
        )
    }

    override fun updateMembership(request: UpdateMembershipDto) {
        val statutNormalise = normaliser(request.membershipStatus)

        val statut = StatutAdhesion.entries.find {
            it.name == statutNormalise
        }

        requireNotNull(statut) {
            "Statut d'adhésion invalide."
        }

        facade.changerAdhesion(
            actorId = UUID.fromString(request.actorId),
            id = UUID.fromString(request.hikerId),
            statut = statut
        )
    }

    override fun addOrganizerCertification(
        request: AddOrganizerCertificationDto
    ) {
        val certification = Certification(
            id = UUID.randomUUID(),
            numero = request.certificationNumber,
            dateDelivrance = request.issueDate,
            dateExpiration = request.expirationDate,
            niveauOrganisateur = lireNiveau(request.organizerLevel)
        )

        facade.ajouterCertification(
            actorId = UUID.fromString(request.actorId),
            id = UUID.fromString(request.hikerId),
            certification = certification
        )
    }

    private fun lireNiveau(valeur: String): NiveauHabilete {
        val niveauNormalise = normaliser(valeur)

        return requireNotNull(
            NiveauHabilete.entries.find {
                it.name == niveauNormalise
            }
        ) {
            "Niveau d'habileté invalide."
        }
    }

    private fun normaliser(valeur: String): String {
        return Normalizer.normalize(
            valeur.trim(),
            Normalizer.Form.NFD
        )
            .replace(Regex("\\p{M}+"), "")
            .uppercase(Locale.ROOT)
    }
}
