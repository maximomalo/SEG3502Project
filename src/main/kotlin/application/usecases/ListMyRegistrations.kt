package application.usecases

import java.time.ZonedDateTime

data class MyRegistrationResponse(
    val id: String,
    val hikeId: String,
    val hikeTitle: String,
    val hikeStart: ZonedDateTime,
    val hikeStatus: String,
    val registrationDeadline: ZonedDateTime,
    val status: String,
    val waitingPosition: Int?
)

interface ListMyRegistrations {
    fun execute(hikerId: String): List<MyRegistrationResponse>
}
