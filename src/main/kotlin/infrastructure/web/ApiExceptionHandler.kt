package infrastructure.web

import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(IllegalArgumentException::class)
    fun invalidRequest(
        exception: IllegalArgumentException
    ): ResponseEntity<Map<String, String>> {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            mapOf(
                "message" to (
                    exception.message ?: "Informations invalides."
                )
            )
        )
    }

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun integrityError(): ResponseEntity<Map<String, String>> {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
            mapOf(
                "message" to "Les données sont en conflit avec les informations enregistrées."
            )
        )
    }
    @ExceptionHandler(IllegalStateException::class)
    fun invalidState(exception: IllegalStateException): ResponseEntity<Map<String, String>> =
        ResponseEntity.status(HttpStatus.CONFLICT).body(
            mapOf("message" to (exception.message ?: "Opération impossible dans cet état.")))

}
