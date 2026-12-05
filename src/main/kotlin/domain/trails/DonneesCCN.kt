package domain.trails

import java.time.ZonedDateTime
import java.util.UUID

data class DonneesCCN(
    val id: UUID,
    val identifiantCCN: String,
    val nom: String,
    val difficulte: Difficulte,
    val randonneePermise: Boolean,
    val saisonsOuverture: Set<Saison>,
    val derniereActualisation: ZonedDateTime,
    val pointDepart: PointDepart,
    val periodesOuverture: List<PeriodeOuverture>
)
