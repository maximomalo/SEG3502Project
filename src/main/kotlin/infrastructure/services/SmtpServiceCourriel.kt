package infrastructure.services

import application.services.ServiceCourriel
import domain.notifications.ContenuMessage
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.MailException
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component

@Component
class SmtpServiceCourriel(
    private val sender: JavaMailSender,
    @Value("\${app.mail.from}")
    private val expediteur: String
) : ServiceCourriel {

    override fun envoyer(
        destinataire: String,
        message: ContenuMessage
    ): Boolean {
        val courriel = SimpleMailMessage()
        courriel.setFrom(expediteur)
        courriel.setTo(destinataire)
        courriel.setSubject(message.objet)
        courriel.setText(message.corps)

        return try {
            sender.send(courriel)
            true
        } catch (exception: MailException) {
            false
        }
    }
}
