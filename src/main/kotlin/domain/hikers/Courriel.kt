package domain.hikers

data class Courriel(
    val valeur: String
) {
    init {
        require(
            Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(valeur)
        ) {
            "Adresse courriel invalide."
        }
    }
}
