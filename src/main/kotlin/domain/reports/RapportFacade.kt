package domain.reports

import domain.authentication.AuthFacade
import java.time.LocalDate
import java.util.UUID

data class DemandeRapport(val sentierId: UUID, val dateDebut: LocalDate, val dateFin: LocalDate) {
    init { require(!dateFin.isBefore(dateDebut)) { "La fin doit suivre le début de la période." } }
}
data class RapportUtilisation(
    val sentierId: UUID, val periodeDebut: LocalDate, val periodeFin: LocalDate,
    val nombreRandonnees: Int, val nombreParticipants: Int, val nombreAnnulations: Int
)
interface SourceStatistiques {
    fun compterRandonnees(d: DemandeRapport): Int
    fun compterConfirmations(d: DemandeRapport): Int
    fun compterAnnulations(d: DemandeRapport): Int
}
class RapportFacade(private val source: SourceStatistiques, private val auth: AuthFacade) {
    fun generer(actorId: UUID, demande: DemandeRapport): RapportUtilisation {
        auth.verifierAdministrateur(actorId)
        return RapportUtilisation(demande.sentierId, demande.dateDebut, demande.dateFin,
            source.compterRandonnees(demande), source.compterConfirmations(demande),
            source.compterAnnulations(demande))
    }
}
