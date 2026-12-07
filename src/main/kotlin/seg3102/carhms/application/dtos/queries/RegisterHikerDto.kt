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
    // Livrable 3 : mot de passe en clair reçu de l'interface, haché par PasswordHasher avant d'atteindre le domaine
    val password: String? = null
)
