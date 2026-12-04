package application.usecases.implementation

import application.dtos.queries.CancelRegistrationDto
import application.usecases.CancelRegistration
import domain.registrations.InscriptionFacade
import java.util.UUID

class CancelRegistrationImpl(
    private val facade: InscriptionFacade
) : CancelRegistration {

    override fun cancelRegistration(request: CancelRegistrationDto) {
        facade.annuler(
            inscriptionId = UUID.fromString(request.registrationId),
            randonneurId = UUID.fromString(request.hikerId)
        )
    }
}
