package application.usecases

data class HikerProfileResponse(
    val id: String,
    val name: String,
    val email: String,
    val skillLevel: String,
    val membershipStatus: String
)

interface GetHikerProfile {
    fun execute(actorId: String, hikerId: String): HikerProfileResponse
}
