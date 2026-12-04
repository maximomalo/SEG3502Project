package domain.hikers

data class ProfilModifie(
    val nom: String,
    val courriel: Courriel,
    val niveau: NiveauHabilete,
    val contactUrgence: ContactUrgence
)
