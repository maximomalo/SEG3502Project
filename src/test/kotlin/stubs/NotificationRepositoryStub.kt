package stubs

import domain.notifications.Notification
import domain.notifications.NotificationRepository
import domain.notifications.StatutEnvoi
import java.util.UUID

class NotificationRepositoryStub : NotificationRepository {
    private val notifications = mutableMapOf<UUID, Notification>()

    val toutes: List<Notification>
        get() = notifications.values.toList()

    override fun save(notification: Notification) {
        notifications[notification.id] = notification
    }

    override fun findPending(): List<Notification> {
        return notifications.values.filter {
            it.statut == StatutEnvoi.EN_ATTENTE ||
                it.statut == StatutEnvoi.ECHEC
        }
    }
}
