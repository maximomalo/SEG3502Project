package domain.notifications

import java.time.ZonedDateTime
import java.util.UUID

enum class TypeNotification {
    INSCRIPTION,
    ATTENTE,
    ANNULATION,
    RAPPEL
}

enum class StatutEnvoi {
    EN_ATTENTE,
    ENVOYE,
    ECHEC
}

data class ContenuMessage(
    val objet: String,
    val corps: String
)

data class TentativeEnvoi(
    val id: UUID,
    val dateHeure: ZonedDateTime,
    val succes: Boolean,
    val detailsErreur: String?
)
