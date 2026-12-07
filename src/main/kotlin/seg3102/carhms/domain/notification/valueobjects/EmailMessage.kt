package seg3102.carhms.domain.notification.valueobjects

import seg3102.carhms.domain.common.DomainException

data class EmailMessage(
    val recipientEmail: String,
    val subject: String,
    val body: String
) {
    init {
        if (recipientEmail.isBlank() || !recipientEmail.contains("@")) {
            throw DomainException("L'adresse courriel du destinataire est invalide.")
        }
        if (subject.isBlank()) {
            throw DomainException("L'objet du courriel ne peut pas être vide.")
        }
        if (body.isBlank()) {
            throw DomainException("Le contenu du courriel ne peut pas être vide.")
        }
    }
}
