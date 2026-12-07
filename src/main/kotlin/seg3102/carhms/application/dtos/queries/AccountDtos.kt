package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate
import java.util.UUID

/** Résultat de l'authentification (UC10) : l'identifiant de session est l'identifiant du membre. */
data class SignedInUserDto(
    val memberId: UUID,
    val email: String,
    val roles: Set<Role>
)

data class HikerProfileDto(
    val id: UUID,
    val firstName: String,
    val lastName: String,
    val phone: String,
    val homeAddress: String,
    val dateOfBirth: LocalDate,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel,
    val membershipStatus: MembershipStatus,
    val certificateNumber: String?,
    val certificationExpiresOn: LocalDate?,
    val maxOrganizerLevel: SkillLevel?
)

data class AccountViewDto(
    val id: UUID,
    val email: String,
    val roles: List<Role>,
    val displayName: String,
    val hiker: HikerProfileDto?
)

data class HikerAdminDto(
    val id: UUID,
    val email: String,
    val firstName: String,
    val lastName: String,
    val phone: String,
    val homeAddress: String,
    val skillLevel: SkillLevel,
    val membershipStatus: MembershipStatus,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val certificateNumber: String?,
    val certificationExpiresOn: LocalDate?,
    val maxOrganizerLevel: SkillLevel?,
    val roles: List<Role>
)
