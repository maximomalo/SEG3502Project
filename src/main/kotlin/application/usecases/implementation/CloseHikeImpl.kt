package application.usecases.implementation

import application.dtos.queries.CloseHikeDto
import application.usecases.CloseHike
import domain.hikes.RandonneeFacade
import java.util.UUID

class CloseHikeImpl(
    private val facade: RandonneeFacade
) : CloseHike {

    override fun closeHike(request: CloseHikeDto) {
        facade.fermer(UUID.fromString(request.hikeId))
    }
}