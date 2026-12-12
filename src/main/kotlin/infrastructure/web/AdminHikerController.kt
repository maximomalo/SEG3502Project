package infrastructure.web

import application.dtos.queries.UpdateMembershipDto
import application.dtos.queries.AddOrganizerCertificationDto
import application.dtos.responses.SignedInUser
import application.usecases.UpdateHiker
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.time.LocalDate

data class UpdateMembershipRequest(
    val membershipStatus: String
)

data class AddCertificationRequest(
    val certificationNumber: String,
    val issueDate: LocalDate,
    val expirationDate: LocalDate,
    val organizerLevel: String
)

@RestController
@RequestMapping("/api/admin/hikers")
class AdminHikerController(
    private val updateHiker: UpdateHiker
) {
    @PutMapping("/{id}/membership")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updateMembership(
        @PathVariable("id") id: String,
        @RequestBody request: UpdateMembershipRequest,
        authentication: Authentication
    ) {
        val user = authentication.principal as SignedInUser

        updateHiker.updateMembership(
            UpdateMembershipDto(
                actorId = user.accountId,
                hikerId = id,
                membershipStatus = request.membershipStatus
            )
        )
    }

    @PostMapping("/{id}/certifications")
    @ResponseStatus(HttpStatus.CREATED)
    fun addCertification(
        @PathVariable("id") id: String,
        @RequestBody request: AddCertificationRequest,
        authentication: Authentication
    ) {
        val user = authentication.principal as SignedInUser

        updateHiker.addOrganizerCertification(
            AddOrganizerCertificationDto(
                actorId = user.accountId,
                hikerId = id,
                certificationNumber = request.certificationNumber,
                issueDate = request.issueDate,
                expirationDate = request.expirationDate,
                organizerLevel = request.organizerLevel
            )
        )
    }
}
