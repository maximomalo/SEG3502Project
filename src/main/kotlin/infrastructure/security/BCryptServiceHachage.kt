package infrastructure.security

import application.services.ServiceHachage
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component

@Component
class BCryptServiceHachage : ServiceHachage {
    private val encoder = BCryptPasswordEncoder(12)

    override fun hacher(motDePasse: String): String {
        require(motDePasse.isNotBlank()) {
            "Le mot de passe est obligatoire."
        }
        require(motDePasse.toByteArray(Charsets.UTF_8).size <= 72) {
            "Le mot de passe dépasse la limite de 72 octets."
        }

        return encoder.encode(motDePasse)
    }

    override fun verifier(
        motDePasse: String,
        hash: String
    ): Boolean {
        if (
            motDePasse.isBlank() ||
            motDePasse.toByteArray(Charsets.UTF_8).size > 72
        ) {
            return false
        }

        return encoder.matches(motDePasse, hash)
    }
}
