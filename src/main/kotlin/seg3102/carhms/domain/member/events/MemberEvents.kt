package seg3102.carhms.domain.member.events

import seg3102.carhms.domain.common.DomainEvent
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

data class MemberRegistered(
    val memberId: UUID,
    val email: String,
    val skillLevel: SkillLevel,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class MemberProfileUpdated(
    val memberId: UUID,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class MembershipStatusChanged(
    val memberId: UUID,
    val oldStatus: MembershipStatus,
    val newStatus: MembershipStatus,
    val updatedBy: UUID,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class SkillLevelChanged(
    val memberId: UUID,
    val oldLevel: SkillLevel,
    val newLevel: SkillLevel,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent

data class LeaderCertificationAssigned(
    val memberId: UUID,
    val certificationNumber: String,
    val maximumLevel: SkillLevel,
    val expiresAt: LocalDate,
    val approvedBy: UUID,
    override val eventId: UUID = UUID.randomUUID(),
    override val occurredAt: LocalDateTime = LocalDateTime.now()
) : DomainEvent
