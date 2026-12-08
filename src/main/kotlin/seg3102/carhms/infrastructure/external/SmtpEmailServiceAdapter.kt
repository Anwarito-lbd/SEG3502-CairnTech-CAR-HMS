package seg3102.carhms.infrastructure.external

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.domain.notification.valueobjects.EmailMessage

@Component
class SmtpEmailServiceAdapter(
    private val mailSenderProvider: ObjectProvider<JavaMailSender>,
    @Value("\${carhms.mail.enabled:false}")
    private val mailEnabled: Boolean,
    @Value("\${carhms.mail.from:no-reply@cairn-club.ca}")
    private val fromAddress: String
) : EmailService {

    private val logger = LoggerFactory.getLogger(SmtpEmailServiceAdapter::class.java)

    override fun send(message: EmailMessage) {
        val mailSender = mailSenderProvider.ifAvailable
        if (!mailEnabled || mailSender == null) {
            logger.info(
                "[EMAIL-SIMULE] À={} | Sujet={} | Corps={}",
                message.recipientEmail,
                message.subject,
                message.body.replace("\n", " ")
            )
            return
        }
        val mail = SimpleMailMessage().apply {
            from = fromAddress
            setTo(message.recipientEmail)
            subject = message.subject
            text = message.body
        }
        mailSender.send(mail)
        logger.info("[EMAIL-SMTP] Envoyé à={} | Sujet={}", message.recipientEmail, message.subject)
    }
}
