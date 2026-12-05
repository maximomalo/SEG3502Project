package application.services

import domain.notifications.Previsions
import java.time.LocalDate

interface ServiceMeteo {
    fun previsions(
        point: String,
        date: LocalDate
    ): Previsions?
}
