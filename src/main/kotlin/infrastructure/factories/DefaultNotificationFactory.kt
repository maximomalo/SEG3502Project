package infrastructure.factories

import domain.notifications.ContenuMessage
import domain.notifications.Notification
import domain.notifications.NotificationFactory
import domain.notifications.TypeNotification
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

@Component
class DefaultNotificationFactory(
    private val clock: Clock
) : NotificationFactory {

    override fun create(
        type: TypeNotification,
        destinataireId: UUID,
        randonneeId: UUID,
        contenu: ContenuMessage
    ): Notification {
        return Notification(
            id = UUID.randomUUID(),
            destinataireId = destinataireId,
            randonneeId = randonneeId,
            type = type,
            contenu = contenu,
            dateCreation = ZonedDateTime.now(clock),
            clock = clock
        )
    }
}
