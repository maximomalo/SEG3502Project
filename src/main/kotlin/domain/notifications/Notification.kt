package domain.notifications

import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

class Notification(
    val id: UUID,
    val destinataireId: UUID,
    val randonneeId: UUID,
    val type: TypeNotification,
    val contenu: ContenuMessage,
    val dateCreation: ZonedDateTime,
    private val clock: Clock = Clock.systemUTC(),
    statutInitial: StatutEnvoi = StatutEnvoi.EN_ATTENTE,
    tentativesInitiales: List<TentativeEnvoi> = emptyList()
) {
    var statut: StatutEnvoi = statutInitial
        private set

    private val tentativesInternes = tentativesInitiales.toMutableList()

    val tentatives: List<TentativeEnvoi>
        get() = tentativesInternes.toList()

    fun marquerEnvoye() {
        statut = StatutEnvoi.ENVOYE

        tentativesInternes.add(
            TentativeEnvoi(
                id = UUID.randomUUID(),
                dateHeure = ZonedDateTime.now(clock),
                succes = true,
                detailsErreur = null
            )
        )
    }

    fun marquerEchec(detailsErreur: String? = null) {
        statut = StatutEnvoi.ECHEC

        tentativesInternes.add(
            TentativeEnvoi(
                id = UUID.randomUUID(),
                dateHeure = ZonedDateTime.now(clock),
                succes = false,
                detailsErreur = detailsErreur
            )
        )
    }
}
