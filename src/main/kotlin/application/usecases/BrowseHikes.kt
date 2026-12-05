package application.usecases

import application.dtos.queries.BrowseHikesDto
import application.dtos.queries.ViewHikeDetailsDto
import domain.hikes.FicheRandonnee

interface BrowseHikes {
    fun browseHikes(request: BrowseHikesDto): List<FicheRandonnee>

    fun viewHikeDetails(request: ViewHikeDetailsDto): FicheRandonnee
}
