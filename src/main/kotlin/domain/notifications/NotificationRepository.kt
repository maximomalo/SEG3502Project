package domain.notifications

interface NotificationRepository {
    fun save(notification: Notification)

    fun findPending(): List<Notification>
}
