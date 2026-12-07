package seg3102.carhms.domain.common

import java.time.LocalDateTime
import java.util.UUID

interface DomainEvent {
    val eventId: UUID
    val occurredAt: LocalDateTime
}
