package application.usecases

import application.dtos.queries.BrowseHikesDto
import application.dtos.queries.ViewHikeDetailsDto
import domain.hikes.FicheRandonnee
import domain.hikes.StatutRandonnee
import domain.trails.Sentier
import domain.trails.SentierFacade

class PublicBrowseHikes(
    private val browseHikes: BrowseHikes
) {
    fun browse(request: BrowseHikesDto): List<FicheRandonnee> {
        return browseHikes.browseHikes(
            request.copy(
                hikerId = null,
                matchSkillLevel = false
            )
        ).filter {
            it.statut == StatutRandonnee.OUVERTE
        }
    }

    fun details(request: ViewHikeDetailsDto): FicheRandonnee {
        val resultat = browseHikes.viewHikeDetails(request)

        require(resultat.statut == StatutRandonnee.OUVERTE) {
            "Cette randonnée nécessite une connexion."
        }

        return resultat
    }
}

class GetTrailCatalog(
    private val sentiers: SentierFacade
) {
    fun execute(): List<Sentier> {
        return sentiers.lister()
    }
}
