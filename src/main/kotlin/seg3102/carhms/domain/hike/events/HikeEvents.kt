package seg3102.carhms.domain.hike.events

import seg3102.carhms.domain.common.DomainEvent
import java.time.LocalDateTime
import java.util.UUID

data class HikeCreated(
    val hikeId: UUID,
    val trailId: UUID,
    val hikeLeaderId: UUID,
    val startDateTime: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class HikeClosed(
    val hikeId: UUID,
    val closedBy: String,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class RegistrationWaitlistExpired(
    val hikeId: UUID,
    val registrationId: UUID,
    val memberId: UUID,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class RegistrationConfirmed(
    val hikeId: UUID,
    val registrationId: UUID,
    val memberId: UUID,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class RegistrationWaitlisted(
    val hikeId: UUID,
    val registrationId: UUID,
    val memberId: UUID,
    val waitlistPosition: Int,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class HikeFull(
    val hikeId: UUID,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class RegistrationCancelled(
    val hikeId: UUID,
    val registrationId: UUID,
    val memberId: UUID,
    val reason: String? = null,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class RegistrationPromoted(
    val hikeId: UUID,
    val registrationId: UUID,
    val memberId: UUID,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class HikeReopened(
    val hikeId: UUID,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class HikeCancelled(
    val hikeId: UUID,
    val cancelledById: UUID,
    val reason: String,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class HikeSuspendedNoLeader(
    val hikeId: UUID,
    val hikeLeaderId: UUID,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent
