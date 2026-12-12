package infrastructure.web

import application.dtos.queries.SignInDto
import application.dtos.responses.SignedInUser
import application.usecases.InvalidCredentialsException
import application.usecases.SignIn
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.security.web.csrf.CsrfTokenRepository
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/auth")
@ConditionalOnWebApplication(
    type = ConditionalOnWebApplication.Type.SERVLET
)
class SessionController(
    private val signIn: SignIn,
    private val contextRepository: SecurityContextRepository,
    private val csrfRepository: CsrfTokenRepository
) {
    @GetMapping("/csrf")
    fun csrf(token: CsrfToken): Map<String, String> {
        return mapOf(
            "token" to token.token,
            "headerName" to token.headerName
        )
    }

    @PostMapping("/login")
    fun login(
        @RequestBody credentials: SignInDto,
        request: HttpServletRequest,
        response: HttpServletResponse
    ): SignedInUser {
        val user = signIn.signIn(credentials)

        val authorities = user.roles.map {
            SimpleGrantedAuthority("ROLE_$it")
        }

        val authentication =
            UsernamePasswordAuthenticationToken.authenticated(
                user,
                null,
                authorities
            )

        ChangeSessionIdAuthenticationStrategy().onAuthentication(
            authentication,
            request,
            response
        )

        CsrfAuthenticationStrategy(csrfRepository).onAuthentication(
            authentication,
            request,
            response
        )

        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = authentication

        SecurityContextHolder.setContext(context)
        contextRepository.saveContext(context, request, response)

        return user
    }

    @GetMapping("/me")
    fun currentUser(authentication: Authentication): SignedInUser {
        return authentication.principal as SignedInUser
    }
}

@RestControllerAdvice
class AuthenticationExceptionHandler {

    @ExceptionHandler(InvalidCredentialsException::class)
    fun invalidCredentials(): ResponseEntity<Map<String, String>> {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
            mapOf(
                "message" to "Courriel ou mot de passe incorrect."
            )
        )
    }
}
