package seg3102.carhms.domain.notification.events

import seg3102.carhms.domain.common.DomainEvent
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import java.time.LocalDateTime
import java.util.UUID

data class NotificationSent(
    val notificationId: UUID,
    val recipientId: UUID,
    val hikeId: UUID?,
    val type: NotificationType,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class NotificationFailed(
    val notificationId: UUID,
    val recipientId: UUID,
    val hikeId: UUID?,
    val type: NotificationType,
    val reason: String,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class ReminderSent(
    val hikeId: UUID,
    val recipientIds: List<UUID>,
    val weatherWarningIncluded: Boolean,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent
