package infrastructure.web

import application.dtos.responses.SignedInUser
import application.usecases.*
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.time.LocalDate

@RestController
class AdministrationController(private val hikers: ListAdminHikers,
    private val managed: ListManagedHikes, private val report: GenerateTrailUsageReport,
    private val maintenance: RunMaintenance) {
    @GetMapping("/api/admin/hikers")
    fun hikers() = hikers.execute()

    @GetMapping("/api/managed/hikes")
    fun managed(authentication: Authentication) =
        managed.execute((authentication.principal as SignedInUser).accountId)

    @GetMapping("/api/admin/reports/trail-usage")
    fun report(authentication: Authentication, @RequestParam("trailId") trailId: String,
        @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) start: LocalDate,
        @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) end: LocalDate) =
        report.execute((authentication.principal as SignedInUser).accountId, trailId, start, end)

    @PostMapping("/api/admin/tasks/close")
    fun close() = mapOf("closed" to maintenance.closeDue())

    @PostMapping("/api/admin/tasks/reminders")
    fun reminders(@RequestBody request: ReminderRequest): Map<String, String> {
        maintenance.sendReminders(request.executionDate)
        return mapOf("message" to "Rappels traités pour les randonnées du ${request.executionDate.plusDays(1)}.")
    }
}
data class ReminderRequest(val executionDate: LocalDate)
