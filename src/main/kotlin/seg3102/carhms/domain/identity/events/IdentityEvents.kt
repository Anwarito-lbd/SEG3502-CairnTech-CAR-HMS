package seg3102.carhms.domain.identity.events

import seg3102.carhms.domain.common.DomainEvent
import java.time.LocalDateTime
import java.util.UUID

data class AccountOpened(
    val accountId: UUID,
    val memberId: UUID,
    val email: String,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class InvitationCodeUsed(
    val invitationId: UUID,
    val code: String,
    val email: String,
    val memberId: UUID,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent
