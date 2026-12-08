package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

data class LeaderCertificationDto(
    val certificationNumber: String,
    val issuedAt: LocalDate,
    val expiresAt: LocalDate,
    val maximumLevel: SkillLevel
)

data class MemberProfileDto(
    val id: UUID,
    val firstName: String,
    val lastName: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val homeAddress: String,
    val birthDate: LocalDate,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val legalGuardianName: String?,
    val membershipStatus: MembershipStatus,
    val skillLevel: SkillLevel,
    val roles: Set<Role>,
    val certification: LeaderCertificationDto?
)

data class MyRegistrationDto(
    val registrationId: UUID,
    val hikeId: UUID,
    val hikeTitle: String,
    val trailName: String,
    val organizerName: String,
    val startDateTime: LocalDateTime,
    val registrationDeadline: LocalDateTime,
    val difficulty: DifficultyLevel,
    val hikeStatus: HikeStatus,
    val registrationStatus: RegistrationStatus,
    val waitlistPosition: Int?,
    val meetingPointLatitude: Double,
    val meetingPointLongitude: Double,
    val registeredAt: LocalDateTime
)

data class HikeDetailDto(
    val summary: HikeSummaryDto,
    val confirmedCount: Int,
    val waitlistCount: Int,
    val myRegistrationStatus: RegistrationStatus?,
    val myWaitlistPosition: Int?,
    val canSignUp: Boolean,
    val canCancelSignUp: Boolean
)

data class InvitationDto(
    val id: UUID,
    val code: String,
    val email: String,
    val issuedAt: LocalDateTime,
    val used: Boolean
)

data class CreateInvitationDto(
    val code: String,
    val email: String,
    val issuedBy: UUID
)

data class SchedulerCloseResultDto(
    val closedHikeIds: List<UUID>,
    val closedCount: Int
)

data class SchedulerReminderResultDto(
    val results: List<ReminderResultDto>,
    val processedHikesCount: Int
)
