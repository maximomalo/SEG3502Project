package application.usecases.implementation

import application.dtos.queries.BrowseHikesDto
import application.dtos.queries.ViewHikeDetailsDto
import application.usecases.BrowseHikes
import domain.hikes.CriteresRecherche
import domain.hikes.FicheRandonnee
import domain.hikes.RandonneeFacade
import domain.trails.Difficulte
import java.text.Normalizer
import java.util.Locale
import java.util.UUID

class BrowseHikesImpl(
    private val facade: RandonneeFacade
) : BrowseHikes {

    override fun browseHikes(
        request: BrowseHikesDto
    ): List<FicheRandonnee> {
        val difficulte = request.difficulty?.let { valeur ->
            val normalisee = Normalizer.normalize(
                valeur.trim(),
                Normalizer.Form.NFD
            )
                .replace(Regex("\\p{M}+"), "")
                .uppercase(Locale.ROOT)
                .replace(Regex("[ -]+"), "_")

            requireNotNull(
                Difficulte.entries.find {
                    it.name == normalisee
                }
            ) {
                "Difficulté invalide."
            }
        }

        return facade.rechercher(
            CriteresRecherche(
                sentierId = request.trailId?.let {
                    UUID.fromString(it)
                },
                date = request.date,
                difficulte = difficulte,
                randonneurId = request.hikerId?.let {
                    UUID.fromString(it)
                },
                correspondreAuNiveau = request.matchSkillLevel
            )
        )
    }

    override fun viewHikeDetails(
        request: ViewHikeDetailsDto
    ): FicheRandonnee {
        return facade.consulter(UUID.fromString(request.hikeId))
    }
}
