package infrastructure.scheduling

import application.usecases.RunMaintenance
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.LocalDate

@Component
@EnableScheduling
@ConditionalOnProperty(name = ["app.scheduling.enabled"], havingValue = "true", matchIfMissing = true)
class HikingScheduler(private val maintenance: RunMaintenance, private val jdbc: JdbcTemplate,
    private val clock: Clock, transactionManager: PlatformTransactionManager) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val tx = TransactionTemplate(transactionManager)

    @Scheduled(fixedDelayString = "\${app.scheduling.close-delay:60000}", initialDelay = 60000)
    fun closeDue() {
        try { maintenance.closeDue() }
        catch (ex: Exception) { logger.error("Échec de la fermeture planifiée", ex) }
    }

    @Scheduled(cron = "\${app.scheduling.reminder-cron:0 0 8 * * *}", zone = "America/Toronto")
    fun reminders() {
        try {
            tx.executeWithoutResult {
                val date = LocalDate.now(clock)
                val locked = jdbc.queryForObject(
                    "SELECT pg_try_advisory_xact_lock(3502, 3)", Boolean::class.javaObjectType) == true
                if (locked) {
                    val inserted = jdbc.update("""
                        INSERT INTO scheduled_runs (task, execution_date) VALUES ('REMINDERS', ?)
                        ON CONFLICT DO NOTHING
                    """.trimIndent(), date)
                    if (inserted == 1) maintenance.sendReminders(date)
                }
            }
        } catch (ex: Exception) { logger.error("Échec des rappels planifiés", ex) }
    }
}
