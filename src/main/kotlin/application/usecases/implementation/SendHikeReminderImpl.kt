package application.usecases.implementation

import application.dtos.queries.SendHikeReminderDto
import application.usecases.SendHikeReminder
import domain.notifications.NotificationFacade

class SendHikeReminderImpl(
    private val facade: NotificationFacade
) : SendHikeReminder {

    override fun sendHikeReminders(request: SendHikeReminderDto) {
        facade.envoyerRappels(request.executionDate)
    }
}
