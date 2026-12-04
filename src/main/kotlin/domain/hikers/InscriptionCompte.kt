package domain.hikers

import java.time.LocalDate

data class InscriptionCompte(
    val courriel: Courriel,
    val codeInvitation: String,
    val decharge: Decharge,
    val nom: String,
    val dateNaissance: LocalDate,
    val niveau: NiveauHabilete,
    val contactUrgence: ContactUrgence
)
