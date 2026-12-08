package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate

data class RegisterHikerDto(
    val invitationCode: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val phone: String,
    val homeAddress: String,
    val dateOfBirth: LocalDate,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel = SkillLevel.BEGINNER,
    val liabilityWaiverAccepted: Boolean,
    val legalGuardianName: String? = null,
    val password: String = "Cairn2026!"
)
