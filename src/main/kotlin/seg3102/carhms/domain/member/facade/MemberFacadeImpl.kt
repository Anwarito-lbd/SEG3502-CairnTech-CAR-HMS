package seg3102.carhms.domain.member.facade

import seg3102.carhms.application.services.DomainEventPublisher
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.common.EntityNotFoundException
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.identity.valueobjects.PasswordHash
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.events.LeaderCertificationAssigned
import seg3102.carhms.domain.member.events.MemberProfileUpdated
import seg3102.carhms.domain.member.events.MemberRegistered
import seg3102.carhms.domain.member.events.MembershipStatusChanged
import seg3102.carhms.domain.member.events.SkillLevelChanged
import seg3102.carhms.domain.member.factories.CertificationFactory
import seg3102.carhms.domain.member.factories.MemberFactory
import seg3102.carhms.domain.member.repositories.MemberRepository
import seg3102.carhms.domain.member.services.MemberRegistrationPolicy
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact
import seg3102.carhms.domain.member.valueobjects.LiabilityWaiver
import seg3102.carhms.domain.member.valueobjects.MemberEligibility
import seg3102.carhms.domain.member.valueobjects.MembershipStatus
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class MemberFacadeImpl(
    private val memberRepository: MemberRepository,
    private val memberFactory: MemberFactory,
    private val certificationFactory: CertificationFactory,
    private val identityFacade: IdentityFacade,
    private val registrationPolicy: MemberRegistrationPolicy,
    private val eventPublisher: DomainEventPublisher,
    private val clock: Clock
) : MemberFacade {

    override fun registerHiker(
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
        passwordHashRaw: String
    ): UUID {
        val now = LocalDateTime.now(clock)
        identityFacade.validateInvitation(invitationCode, email)

        if (memberRepository.findByEmail(email) != null) {
            throw DomainException("Un membre est déjà enregistré avec l'adresse courriel '$email'.")
        }

        val guardian = registrationPolicy.validate(
            birthDate = birthDate,
            waiverAccepted = liabilityWaiverAccepted,
            legalGuardianName = legalGuardianName,
            today = now.toLocalDate()
        )

        val member = memberFactory.create(
            firstName = firstName,
            lastName = lastName,
            birthDate = birthDate,
            email = email,
            phone = phone,
            address = address,
            emergencyContact = emergencyContact,
            legalGuardian = guardian,
            liabilityWaiver = LiabilityWaiver(acceptedAt = now),
            skillLevel = skillLevel
        )

        memberRepository.save(member)

        try {
            identityFacade.openAccount(
                memberId = member.id,
                email = email,
                passwordHash = PasswordHash(passwordHashRaw),
                code = invitationCode
            )
        } catch (ex: RuntimeException) {
            // HM10 : cohérence entre création du membre, ouverture du compte et consommation du code
            memberRepository.deleteById(member.id)
            throw ex
        }

        eventPublisher.publish(
            MemberRegistered(
                memberId = member.id,
                email = member.email,
                skillLevel = member.skillLevel,
                occurredAt = now
            )
        )
        return member.id
    }

    override fun updateProfile(
        memberId: UUID,
        firstName: String,
        lastName: String,
        phone: String,
        address: Address,
        emergencyContact: EmergencyContact,
        skillLevel: SkillLevel
    ): Boolean {
        val member = findMember(memberId)
        val oldLevel = member.skillLevel
        val levelChanged = member.updateProfile(
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            address = address,
            emergencyContact = emergencyContact,
            skillLevel = skillLevel
        )
        memberRepository.save(member)

        val now = LocalDateTime.now(clock)
        eventPublisher.publish(
            MemberProfileUpdated(
                memberId = member.id,
                occurredAt = now
            )
        )
        if (levelChanged) {
            eventPublisher.publish(
                SkillLevelChanged(
                    memberId = member.id,
                    oldLevel = oldLevel,
                    newLevel = skillLevel,
                    occurredAt = now
                )
            )
        }
        return true
    }

    override fun updateMembershipStatus(
        memberId: UUID,
        newStatus: MembershipStatus,
        updatedBy: UUID
    ): Boolean {
        if (!identityFacade.isAdmin(updatedBy)) {
            throw DomainException("Seul un administrateur est autorisé à modifier le statut d'adhésion.")
        }
        val member = findMember(memberId)
        val oldStatus = member.status
        member.updateMembershipStatus(newStatus)
        memberRepository.save(member)

        eventPublisher.publish(
            MembershipStatusChanged(
                memberId = member.id,
                oldStatus = oldStatus,
                newStatus = newStatus,
                updatedBy = updatedBy,
                occurredAt = LocalDateTime.now(clock)
            )
        )
        return true
    }

    override fun assignLeaderCertification(
        memberId: UUID,
        certificationNumber: String,
        issuedAt: LocalDate,
        expiresAt: LocalDate,
        maximumLevel: SkillLevel,
        approvedBy: UUID
    ): Boolean {
        if (!identityFacade.isAdmin(approvedBy)) {
            throw DomainException("Seul un administrateur est autorisé à attribuer une certification de chef de randonnée.")
        }
        val today = LocalDate.now(clock)
        if (expiresAt.isBefore(today)) {
            throw DomainException("Impossible d'enregistrer une certification déjà expirée.")
        }
        val member = findMember(memberId)
        val certification = certificationFactory.create(
            certificationNumber = certificationNumber,
            issuedAt = issuedAt,
            expiresAt = expiresAt,
            maximumLevel = maximumLevel,
            approvedBy = approvedBy
        )
        member.assignCertification(certification)
        memberRepository.save(member)
        identityFacade.assignRole(member.id, Role.HIKE_LEADER)

        eventPublisher.publish(
            LeaderCertificationAssigned(
                memberId = member.id,
                certificationNumber = certification.certificationNumber,
                maximumLevel = certification.maximumLevel,
                expiresAt = certification.expiresAt,
                approvedBy = approvedBy,
                occurredAt = LocalDateTime.now(clock)
            )
        )
        return true
    }

    override fun findMember(memberId: UUID): Member =
        memberRepository.findById(memberId)
            ?: throw EntityNotFoundException("Membre introuvable : $memberId")

    override fun findMemberByEmail(email: String): Member? =
        memberRepository.findByEmail(email)

    override fun findAllMembers(): List<Member> =
        memberRepository.findAll().sortedBy { it.lastName.lowercase() }

    override fun getEligibility(memberId: UUID): MemberEligibility {
        val member = findMember(memberId)
        return MemberEligibility(
            memberId = member.id,
            email = member.email,
            active = member.isActive(),
            skillLevel = member.skillLevel
        )
    }

    override fun getLeaderCertification(leaderId: UUID): LeaderCertification? =
        findMember(leaderId).leaderCertification

    override fun getSkillLevel(memberId: UUID): SkillLevel =
        findMember(memberId).skillLevel
}
