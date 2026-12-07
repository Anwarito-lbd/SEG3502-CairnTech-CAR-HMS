package seg3102.carhms.domain.member.entities

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.LegalGuardian
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate
import java.util.UUID

class Member(
    val id: UUID,
    firstName: String,
    lastName: String,
    val birthDate: LocalDate,
    val email: String,
    phone: String,
    address: Address,
    emergencyContact: EmergencyContact,
    val legalGuardian: LegalGuardian?,
    val liabilityWaiver: LiabilityWaiver,
    status: MembershipStatus = MembershipStatus.ACTIVE,
    skillLevel: SkillLevel = SkillLevel.BEGINNER,
    leaderCertification: LeaderCertification? = null
) {
    var firstName: String = firstName
        private set
    var lastName: String = lastName
        private set
    var phone: String = phone
        private set
    var address: Address = address
        private set
    var emergencyContact: EmergencyContact = emergencyContact
        private set
    var status: MembershipStatus = status
        private set
    var skillLevel: SkillLevel = skillLevel
        private set
    var leaderCertification: LeaderCertification? = leaderCertification
        private set

    init {
        if (firstName.isBlank() || lastName.isBlank()) {
            throw DomainException("Le prénom et le nom du membre sont obligatoires.")
        }
        if (email.isBlank() || !email.contains("@")) {
            throw DomainException("L'adresse courriel du membre est invalide.")
        }
        if (phone.isBlank()) {
            throw DomainException("Le numéro de téléphone du membre est obligatoire.")
        }
    }

    fun updateProfile(
        firstName: String,
        lastName: String,
        phone: String,
        address: Address,
        emergencyContact: EmergencyContact,
        skillLevel: SkillLevel
    ): Boolean {
        if (firstName.isBlank() || lastName.isBlank()) {
            throw DomainException("Le prénom et le nom du membre sont obligatoires.")
        }
        if (phone.isBlank()) {
            throw DomainException("Le numéro de téléphone du membre est obligatoire.")
        }
        val levelChanged = this.skillLevel != skillLevel
        this.firstName = firstName.trim()
        this.lastName = lastName.trim()
        this.phone = phone.trim()
        this.address = address
        this.emergencyContact = emergencyContact
        this.skillLevel = skillLevel
        return levelChanged
    }

    fun updateMembershipStatus(newStatus: MembershipStatus) {
        this.status = newStatus
    }

    fun assignCertification(certification: LeaderCertification) {
        this.leaderCertification = certification
    }

    fun isActive(): Boolean = status == MembershipStatus.ACTIVE

    fun fullName(): String = "$firstName $lastName"
}
