package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.util.UUID

data class UpdateHikerProfileDto(
    val hikerId: UUID,
    val firstName: String,
    val lastName: String,
    val phone: String,
    val homeAddress: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel
)
