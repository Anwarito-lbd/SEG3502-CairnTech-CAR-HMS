package seg3102.carhms.infrastructure.external

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.domain.notification.valueobjects.EmailMessage

/** Envoi SMTP (Mailpit en développement et dans Docker Compose : interface web sur le port 8025). */
@Component
class SmtpEmailService(
    private val mailSender: JavaMailSender,
    @Value("\${carhms.mail.from}") private val from: String
) : EmailService {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(message: EmailMessage) {
        val mail = SimpleMailMessage()
        mail.from = from
        mail.setTo(message.recipientEmail)
        mail.subject = message.subject
        mail.text = message.body
        mailSender.send(mail)
        log.info("Courriel envoyé : {}", message.subject)
    }
}
