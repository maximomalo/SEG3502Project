package application.usecases.implementation

import application.dtos.queries.RegisterForHikeDto
import application.usecases.RegisterForHike
import domain.registrations.InscriptionFacade
import java.util.UUID

class RegisterForHikeImpl(
    private val facade: InscriptionFacade
) : RegisterForHike {

    override fun registerForHike(request: RegisterForHikeDto) {
        facade.inscrire(
            randonneeId = UUID.fromString(request.hikeId),
            randonneurId = UUID.fromString(request.hikerId)
        )
    }
}
