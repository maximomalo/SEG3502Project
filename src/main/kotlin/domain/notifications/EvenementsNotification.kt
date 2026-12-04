package domain.notifications

import java.util.UUID

data class NotificationCreee(
    val notificationId: UUID
)

data class NotificationEnvoyee(
    val notificationId: UUID
)

data class EnvoiEchoue(
    val notificationId: UUID
)
