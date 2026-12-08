package seg3102.carhms.domain.member.facade

import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.MemberEligibility
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.LocalDate
import java.util.UUID

interface MemberFacade {
    fun registerHiker(
        invitationCode: String,
        email: String,
        firstName: String,
        lastName: String,
        phone: String,
        address: Address,
        birthDate: LocalDate,
        emergencyContact: EmergencyContact,
        skillLevel: SkillLevel,
        liabilityWaiverAccepted: Boolean,
        legalGuardianName: String?,
        passwordHashRaw: String = "bcrypt-initial-hash"
    ): UUID

    fun updateProfile(
        memberId: UUID,
        firstName: String,
        lastName: String,
        phone: String,
        address: Address,
        emergencyContact: EmergencyContact,
        skillLevel: SkillLevel
    ): Boolean

    fun updateMembershipStatus(
        memberId: UUID,
        newStatus: MembershipStatus,
        updatedBy: UUID
    ): Boolean

    fun assignLeaderCertification(
        memberId: UUID,
        certificationNumber: String,
        issuedAt: LocalDate,
        expiresAt: LocalDate,
        maximumLevel: SkillLevel,
        approvedBy: UUID
    ): Boolean

    fun findMember(memberId: UUID): Member
    fun findMemberByEmail(email: String): Member?
    fun findAllMembers(): List<Member>
    fun getEligibility(memberId: UUID): MemberEligibility
    fun getLeaderCertification(leaderId: UUID): LeaderCertification?
    fun getSkillLevel(memberId: UUID): SkillLevel
}
