package seg3102.carhms.domain.identity.factories

import seg3102.carhms.domain.identity.entities.InvitationCode
import java.time.LocalDateTime

interface InvitationCodeFactory {
    fun create(
        code: String,
        email: String,
        issuedAt: LocalDateTime
    ): InvitationCode
}
