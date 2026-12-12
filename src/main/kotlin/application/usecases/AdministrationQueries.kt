package application.usecases

import java.time.LocalDate
import java.time.ZonedDateTime

data class CertificationSummary(val number: String, val issueDate: LocalDate,
    val expirationDate: LocalDate, val level: String)
data class AdminHikerSummary(val id: String, val name: String, val email: String,
    val skillLevel: String, val membershipStatus: String, val certifications: List<CertificationSummary>)
interface ListAdminHikers { fun execute(): List<AdminHikerSummary> }

data class ManagedHikeSummary(val id: String, val title: String, val start: ZonedDateTime,
    val deadline: ZonedDateTime, val status: String, val trailName: String)
interface ListManagedHikes {
    fun execute(actorId: String): List<ManagedHikeSummary>
}

interface DueHikes { fun findIds(): List<String> }
interface RunMaintenance {
    fun closeDue(): Int
    fun sendReminders(executionDate: LocalDate)
}
