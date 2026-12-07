package seg3102.carhms.domain.identity.entities

import seg3102.carhms.domain.common.DomainException
import java.time.LocalDateTime
import java.util.UUID

class InvitationCode(
    val id: UUID,
    val code: String,
    val email: String,
    val issuedAt: LocalDateTime,
    used: Boolean = false
) {
    var used: Boolean = used
        private set

    init {
        if (code.isBlank()) {
            throw DomainException("Le code d'invitation ne peut pas être vide.")
        }
        if (email.isBlank() || !email.contains("@")) {
            throw DomainException("Le courriel associé au code d'invitation est invalide.")
        }
    }

    fun isValid(email: String): Boolean =
        !used && this.email.equals(email.trim(), ignoreCase = true)

    fun markAsUsed() {
        if (used) {
            throw DomainException("Le code d'invitation '$code' a déjà été utilisé.")
        }
        used = true
    }
}
