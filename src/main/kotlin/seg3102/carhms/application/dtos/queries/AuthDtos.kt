package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.util.UUID

data class SignInDto(
    val email: String,
    val password: String
)

data class SignOutDto(
    val token: String
)

data class AuthSessionDto(
    val token: String,
    val accountId: UUID,
    val memberId: UUID,
    val email: String,
    val fullName: String,
    val roles: Set<Role>,
    val skillLevel: SkillLevel,
    val membershipStatus: MembershipStatus,
    val certifiedLeader: Boolean,
    val maxOrganizerLevel: SkillLevel?
)
