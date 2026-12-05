package domain.hikes

import domain.trails.Difficulte
import java.time.LocalDate
import java.util.UUID

data class CriteresRecherche(
    val sentierId: UUID? = null,
    val date: LocalDate? = null,
    val difficulte: Difficulte? = null,
    val randonneurId: UUID? = null,
    val correspondreAuNiveau: Boolean = false
)
