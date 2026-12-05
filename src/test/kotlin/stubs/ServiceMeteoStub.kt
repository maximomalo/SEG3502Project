package stubs

import application.services.ServiceMeteo
import domain.notifications.Previsions
import java.time.LocalDate

data class DemandeMeteo(
    val point: String,
    val date: LocalDate
)

class ServiceMeteoStub : ServiceMeteo {
    var indisponible = false
    var resultat: Previsions? = Previsions(
        pluie = false,
        neige = false
    )

    private val appelsInternes = mutableListOf<DemandeMeteo>()

    val appels: List<DemandeMeteo>
        get() = appelsInternes.toList()

    override fun previsions(
        point: String,
        date: LocalDate
    ): Previsions? {
        appelsInternes.add(DemandeMeteo(point, date))

        check(!indisponible) {
            "Le service météo est indisponible."
        }

        return resultat
    }
}
