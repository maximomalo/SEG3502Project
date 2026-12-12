package infrastructure.web

import application.dtos.queries.*
import application.dtos.responses.SignedInUser
import application.usecases.*
import domain.hikes.FicheRandonnee
import domain.trails.Sentier
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.time.LocalDate
import java.time.ZonedDateTime

data class CreateHikeRequest(
    val trailId: String,
    val title: String,
    val description: String,
    val startDateTime: ZonedDateTime,
    val durationMinutes: Int,
    val capacity: Int,
    val registrationDeadline: ZonedDateTime
)

data class CancelHikeRequest(
    val reason: String
)

@RestController
@RequestMapping("/api/hikes")
class HikeController(
    private val browseHikes: BrowseHikes,
    private val publicBrowseHikes: PublicBrowseHikes,
    private val createHike: CreateHike,
    private val registerForHike: RegisterForHike,
    private val cancelHike: CancelHike
) {
    @GetMapping
    fun list(
        @RequestParam(name = "trailId", required = false)
        trailId: String?,

        @RequestParam(name = "date", required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        date: LocalDate?,

        @RequestParam(name = "difficulty", required = false)
        difficulty: String?,

        @RequestParam(name = "matchSkillLevel", defaultValue = "false")
        matchSkillLevel: Boolean,

        authentication: Authentication?
    ): List<FicheRandonnee> {
        val user = authentication?.principal as? SignedInUser

        val request = BrowseHikesDto(
            trailId = trailId,
            date = date,
            difficulty = difficulty,
            hikerId = user?.hikerId,
            matchSkillLevel = matchSkillLevel
        )

        return if (user == null) {
            publicBrowseHikes.browse(request)
        } else {
            browseHikes.browseHikes(request)
        }
    }

    @GetMapping("/{id}")
    fun details(
        @PathVariable("id") id: String,
        authentication: Authentication?
    ): FicheRandonnee {
        val request = ViewHikeDetailsDto(id)
        val user = authentication?.principal as? SignedInUser

        return if (user == null) {
            publicBrowseHikes.details(request)
        } else {
            browseHikes.viewHikeDetails(request)
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @RequestBody request: CreateHikeRequest,
        authentication: Authentication
    ): Map<String, String> {
        val user = authentication.principal as SignedInUser

        createHike.createHike(
            CreateHikeDto(
                organizerId = user.hikerId,
                trailId = request.trailId,
                title = request.title,
                description = request.description,
                startDateTime = request.startDateTime,
                durationMinutes = request.durationMinutes,
                capacity = request.capacity,
                registrationDeadline = request.registrationDeadline
            )
        )

        return mapOf("message" to "Randonnée créée.")
    }

    @PostMapping("/{id}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(
        @PathVariable("id") id: String,
        authentication: Authentication
    ): Map<String, String> {
        val user = authentication.principal as SignedInUser

        registerForHike.registerForHike(
            RegisterForHikeDto(
                hikerId = user.hikerId,
                hikeId = id
            )
        )

        return mapOf(
            "message" to "Inscription enregistrée. Consultez votre courriel pour la confirmation ou la position en attente."
        )
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun cancel(
        @PathVariable("id") id: String,
        @RequestBody request: CancelHikeRequest,
        authentication: Authentication
    ) {
        val user = authentication.principal as SignedInUser

        cancelHike.cancelHike(
            CancelHikeDto(
                hikeId = id,
                actorId = user.accountId,
                reason = request.reason
            )
        )
    }
}

@RestController
class RegistrationManagementController(
    private val cancelRegistration: CancelRegistration
) {
    @DeleteMapping("/api/registrations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun cancel(
        @PathVariable("id") id: String,
        authentication: Authentication
    ) {
        val user = authentication.principal as SignedInUser

        cancelRegistration.cancelRegistration(
            CancelRegistrationDto(
                hikerId = user.hikerId,
                registrationId = id
            )
        )
    }
}

@RestController
class TrailController(
    private val catalog: GetTrailCatalog
) {
    @GetMapping("/api/trails")
    fun list(): List<Sentier> {
        return catalog.execute()
    }
}
