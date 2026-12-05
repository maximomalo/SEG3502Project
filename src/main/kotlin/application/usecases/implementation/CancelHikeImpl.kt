package application.usecases.implementation

import application.dtos.queries.CancelHikeDto
import application.usecases.CancelHike
import domain.hikes.RandonneeFacade
import java.util.UUID

class CancelHikeImpl(
    private val facade: RandonneeFacade
) : CancelHike {

    override fun cancelHike(request: CancelHikeDto) {
        facade.annuler(
            randonneeId = UUID.fromString(request.hikeId),
            motif = request.reason,
            auteurId = UUID.fromString(request.actorId)
        )
    }
}
