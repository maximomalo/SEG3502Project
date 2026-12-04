package domain.trails

import java.time.ZonedDateTime
import java.util.UUID

class Sentier(
    val id: UUID,
    val identifiantCCN: String,
    val nom: String,
    val difficulte: Difficulte,
    val randonneePermise: Boolean,
    saisonsOuverture: Set<Saison>,
    val derniereActualisation: ZonedDateTime,
    val pointDepart: PointDepart,
    periodesOuverture: List<PeriodeOuverture>
) {
    private val saisonsInternes = saisonsOuverture.toSet()
    private val periodesInternes = periodesOuverture.toList()

    val saisonsOuverture: Set<Saison>
        get() = saisonsInternes.toSet()

    val periodesOuverture: List<PeriodeOuverture>
        get() = periodesInternes.toList()

    init {
        require(identifiantCCN.isNotBlank()) {
            "L'identifiant CCN est obligatoire."
        }
        require(nom.isNotBlank()) {
            "Le nom du sentier est obligatoire."
        }
        require(periodesInternes.isNotEmpty()) {
            "Au moins une période d'ouverture est obligatoire."
        }
    }
}
