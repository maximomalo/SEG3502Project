package infrastructure.web

import application.dtos.responses.SignedInUser
import application.usecases.ListMyRegistrations
import application.usecases.MyRegistrationResponse
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class MyRegistrationsController(
    private val listMyRegistrations: ListMyRegistrations
) {
    @GetMapping("/api/my/registrations")
    fun list(
        authentication: Authentication
    ): List<MyRegistrationResponse> {
        val user = authentication.principal as SignedInUser

        return listMyRegistrations.execute(user.hikerId)
    }
}
