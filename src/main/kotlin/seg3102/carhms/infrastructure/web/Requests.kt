package seg3102.carhms.infrastructure.web

import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate
import java.time.LocalDateTime

data class LoginRequest(val email: String, val password: String)

data class RegisterRequest(
    val invitationCode: String,
    val email: String,
    val password: String,
    val firstName: String,
    val lastName: String,
    val phone: String,
    val homeAddress: String,
    val dateOfBirth: LocalDate,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel = SkillLevel.BEGINNER,
    val liabilityWaiverAccepted: Boolean = false,
    val legalGuardianName: String? = null
)

data class CreateHikeRequest(
    val trailId: String,
    val title: String,
    val description: String,
    val startDateTime: LocalDateTime,
    val plannedDurationMinutes: Int,
    val registrationDeadline: LocalDateTime,
    val capacity: Int,
    val meetingPointLatitude: Double? = null,
    val meetingPointLongitude: Double? = null
)

data class CancelHikeRequest(val reason: String)

data class ProfileRequest(
    val firstName: String,
    val lastName: String,
    val phone: String,
    val homeAddress: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel
)

data class MembershipRequest(val status: MembershipStatus)

data class CertificationRequest(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expirationDate: LocalDate,
    val maxOrganizerLevel: SkillLevel
)

data class WeatherUrlRequest(val baseUrl: String)
