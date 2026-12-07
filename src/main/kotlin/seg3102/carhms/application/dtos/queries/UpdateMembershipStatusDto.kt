package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import java.util.UUID

data class UpdateMembershipStatusDto(
    val hikerId: UUID,
    val status: MembershipStatus,
    val updatedBy: UUID
)
