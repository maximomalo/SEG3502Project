package application.services

import domain.notifications.ContenuMessage

interface ServiceCourriel {
    fun envoyer(
        destinataire: String,
        message: ContenuMessage
    ): Boolean
}
