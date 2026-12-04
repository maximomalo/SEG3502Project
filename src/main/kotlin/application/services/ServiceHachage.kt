package application.services

interface ServiceHachage {
    fun hacher(motDePasse: String): String

    fun verifier(motDePasse: String, hash: String): Boolean
}
