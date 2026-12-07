package seg3102.carhms.domain.member.factories

import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.LegalGuardian
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate

interface MemberFactory {
    fun create(
        firstName: String,
        lastName: String,
        birthDate: LocalDate,
        email: String,
        phone: String,
        address: Address,
        emergencyContact: EmergencyContact,
        legalGuardian: LegalGuardian?,
        liabilityWaiver: LiabilityWaiver,
        skillLevel: SkillLevel
    ): Member
}
