package seg3102.carhms.domain.member.valueobjects

import java.util.UUID

data class MemberEligibility(
    val memberId: UUID,
    val email: String,
    val active: Boolean,
    val skillLevel: SkillLevel
)
