package infrastructure.config

import application.dtos.queries.CloseHikeDto
import application.dtos.queries.SendHikeReminderDto
import application.usecases.*
import domain.authentication.AuthFacade
import domain.reports.*
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.LocalDate
import java.util.UUID

@Configuration
class MaintenanceConfiguration {
    @Bean
    fun generateTrailUsageReport(source: SourceStatistiques, auth: AuthFacade,
        transactionManager: PlatformTransactionManager): GenerateTrailUsageReport {
        val facade = RapportFacade(source, auth)
        val tx = TransactionTemplate(transactionManager).apply {
            isReadOnly = true
            isolationLevel = org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ
        }
        return object : GenerateTrailUsageReport {
            override fun execute(actorId: String, trailId: String, start: LocalDate, end: LocalDate): RapportUtilisation =
                checkNotNull(tx.execute { facade.generer(UUID.fromString(actorId),
                    DemandeRapport(UUID.fromString(trailId), start, end)) })
        }
    }
    @Bean
    fun runMaintenance(due: DueHikes, close: CloseHike, reminders: SendHikeReminder): RunMaintenance =
        object : RunMaintenance {
            override fun closeDue(): Int {
                val ids = due.findIds()
                ids.forEach { close.closeHike(CloseHikeDto(it)) }
                return ids.size
            }
            override fun sendReminders(executionDate: LocalDate) {
                reminders.sendHikeReminders(SendHikeReminderDto(executionDate))
            }
        }
}
