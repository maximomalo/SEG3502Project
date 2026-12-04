package stubs

import domain.notifications.ContenuMessage
import domain.notifications.Notification
import domain.notifications.NotificationFactory
import domain.notifications.TypeNotification
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

class NotificationFactoryStub(
    private val clock: Clock = Clock.systemUTC()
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
