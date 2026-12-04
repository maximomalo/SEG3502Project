package domain.notifications

import java.util.UUID

interface NotificationFactory {
    fun create(
        type: TypeNotification,
        destinataireId: UUID,
        randonneeId: UUID,
        contenu: ContenuMessage
    ): Notification
}
