package application.usecases

import domain.reports.RapportUtilisation
import java.time.LocalDate

interface GenerateTrailUsageReport {
    fun execute(actorId: String, trailId: String, start: LocalDate, end: LocalDate): RapportUtilisation
}
