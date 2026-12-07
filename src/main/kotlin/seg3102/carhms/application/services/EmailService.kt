package seg3102.carhms.application.services

import seg3102.carhms.domain.notification.valueobjects.EmailMessage

interface EmailService {
    fun send(message: EmailMessage)
}
