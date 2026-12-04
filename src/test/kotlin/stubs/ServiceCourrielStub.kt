package stubs

import application.services.ServiceCourriel
import domain.notifications.ContenuMessage

data class CourrielTest(
    val destinataire: String,
    val message: ContenuMessage,
    val succes: Boolean
)

class ServiceCourrielStub : ServiceCourriel {
    var accepterEnvoi = true

    private val tentativesInternes = mutableListOf<CourrielTest>()

    val tentatives: List<CourrielTest>
        get() = tentativesInternes.toList()

    val envoyes: List<CourrielTest>
        get() = tentativesInternes.filter { it.succes }

    override fun envoyer(
        destinataire: String,
        message: ContenuMessage
    ): Boolean {
        tentativesInternes.add(
            CourrielTest(
                destinataire = destinataire,
                message = message,
                succes = accepterEnvoi
            )
        )

        return accepterEnvoi
    }
}
