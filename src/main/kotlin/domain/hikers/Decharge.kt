package domain.hikers

import java.time.ZonedDateTime

data class Decharge(
    val dateAcceptation: ZonedDateTime,
    val nomTuteur: String? = null
)
