package infrastructure.security

import jakarta.servlet.DispatcherType
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.security.web.csrf.CsrfTokenRepository
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler

@Configuration
@ConditionalOnWebApplication(
    type = ConditionalOnWebApplication.Type.SERVLET
)
class SecurityConfiguration {

    @Bean
    fun securityContextRepository(): SecurityContextRepository {
        return HttpSessionSecurityContextRepository()
    }

    @Bean
    fun csrfTokenRepository(): CsrfTokenRepository {
        return CookieCsrfTokenRepository.withHttpOnlyFalse().apply {
            setCookiePath("/")
        }
    }

    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        contextRepository: SecurityContextRepository,
        csrfRepository: CsrfTokenRepository
    ): SecurityFilterChain {
        http
            .securityContext {
                it.securityContextRepository(contextRepository)
            }
            .csrf {
                it.csrfTokenRepository(csrfRepository)
                it.csrfTokenRequestHandler(
                    CsrfTokenRequestAttributeHandler()
                )
            }
            .authorizeHttpRequests {
                it.dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll()

                it.requestMatchers(
                    HttpMethod.GET,
                    "/api/health",
                    "/actuator/health",
                    "/api/auth/csrf", "/api/hikes", "/api/hikes/**"
                ).permitAll()

                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/register",
                    "/api/auth/login"
                ).permitAll()

                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/hikes"
                ).hasRole("ORGANISATEUR")

                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/hikes/*/registrations"
                ).hasRole("RANDONNEUR")

                it.requestMatchers(
                    HttpMethod.DELETE,
                    "/api/registrations/*"
                ).hasRole("RANDONNEUR")

                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/hikes/*/cancel"
                ).hasAnyRole("ORGANISATEUR", "ADMINISTRATEUR")

                it.requestMatchers("/api/admin/**").hasRole("ADMINISTRATEUR")
                it.requestMatchers("/api/managed/**").hasAnyRole("ORGANISATEUR", "ADMINISTRATEUR")
                it.anyRequest().authenticated()
            }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .requestCache { it.disable() }
            .exceptionHandling {
                it.authenticationEntryPoint { _, response, _ ->
                    response.status = 401
                    response.contentType = "application/json"
                    response.writer.write(
                        """{"message":"Connexion requise."}"""
                    )
                }

                it.accessDeniedHandler { _, response, _ ->
                    response.status = 403
                    response.contentType = "application/json"
                    response.writer.write(
                        """{"message":"Acces refuse ou jeton CSRF invalide."}"""
                    )
                }
            }
            .logout {
                it.logoutUrl("/api/auth/logout")
                it.invalidateHttpSession(true)
                it.clearAuthentication(true)
                it.deleteCookies("JSESSIONID", "XSRF-TOKEN")
                it.logoutSuccessHandler { _, response, _ ->
                    response.status = 204
                }
                it.permitAll()
            }

        return http.build()
    }
}
