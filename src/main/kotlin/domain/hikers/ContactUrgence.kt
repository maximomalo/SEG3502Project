package domain.hikers

data class ContactUrgence(
    val nom: String,
    val telephone: String,
    val lien: String
) {
    init {
        require(nom.isNotBlank()) {
            "Le nom du contact d'urgence est obligatoire."
        }
        require(telephone.isNotBlank()) {
            "Le téléphone du contact d'urgence est obligatoire."
        }
        require(lien.isNotBlank()) {
            "Le lien avec le contact d'urgence est obligatoire."
        }
    }
}
