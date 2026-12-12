package infrastructure.web

import application.dtos.queries.UpdateHikerProfileDto
import application.dtos.responses.SignedInUser
import application.usecases.GetHikerProfile
import application.usecases.HikerProfileResponse
import application.usecases.UpdateHiker
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

data class UpdateMyProfileRequest(
    val firstName: String,
    val lastName: String,
    val email: String,
    val skillLevel: String
)

@RestController
@RequestMapping("/api/profile")
class ProfileController(
    private val getHikerProfile: GetHikerProfile,
    private val updateHiker: UpdateHiker
) {
    @GetMapping
    fun getProfile(
        authentication: Authentication
    ): HikerProfileResponse {
        val user = authentication.principal as SignedInUser

        return getHikerProfile.execute(
            actorId = user.accountId,
            hikerId = user.hikerId
        )
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updateProfile(
        @RequestBody request: UpdateMyProfileRequest,
        authentication: Authentication
    ) {
        val user = authentication.principal as SignedInUser

        updateHiker.updateProfile(
            UpdateHikerProfileDto(
                actorId = user.accountId,
                hikerId = user.hikerId,
                firstName = request.firstName,
                lastName = request.lastName,
                email = request.email,
                skillLevel = request.skillLevel
            )
        )
    }
}