package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate
import java.util.UUID

data class RegisterCertificationDto(
    val hikerId: UUID,
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expirationDate: LocalDate,
    val maxOrganizerLevel: SkillLevel,
    val approvedBy: UUID
)
