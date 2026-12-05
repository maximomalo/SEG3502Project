package application.usecases.implementation

import application.dtos.queries.CreateHikeDto
import application.usecases.CreateHike
import domain.hikes.DonneesRandonnee
import domain.hikes.RandonneeFacade
import java.util.UUID

class CreateHikeImpl(
    private val facade: RandonneeFacade
) : CreateHike {

    override fun createHike(request: CreateHikeDto) {
        facade.creer(
            DonneesRandonnee(
                titre = request.title.trim(),
                description = request.description.trim(),
                dateDebut = request.startDateTime,
                dateLimite = request.registrationDeadline,
                sentierId = UUID.fromString(request.trailId),
                organisateurId = UUID.fromString(request.organizerId),
                capacite = request.capacity,
                duree = request.durationMinutes
            )
        )
    }
}
