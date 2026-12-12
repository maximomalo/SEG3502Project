package infrastructure.web

import application.dtos.queries.RegisterHikerDto
import application.usecases.RegisterHiker
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/auth")
class RegistrationController(
    private val registerHiker: RegisterHiker
) {
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(
        @RequestBody request: RegisterHikerDto
    ): Map<String, String> {
        registerHiker.registerHiker(request)

        return mapOf(
            "message" to "Compte créé avec succès."
        )
    }
}
