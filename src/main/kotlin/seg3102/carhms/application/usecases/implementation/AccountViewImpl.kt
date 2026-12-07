package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.AccountViewDto
import seg3102.carhms.application.dtos.queries.HikerAdminDto
import seg3102.carhms.application.dtos.queries.HikerProfileDto
import seg3102.carhms.application.usecases.AccountView
import seg3102.carhms.application.usecases.ListHikers
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.common.EntityNotFoundException
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.member.entities.Member
import seg3102.carhms.domain.member.facade.MemberFacade
import java.util.UUID

class AccountViewImpl(
    private val identityFacade: IdentityFacade,
    private val memberFacade: MemberFacade
) : AccountView {
    override fun me(memberId: UUID): AccountViewDto {
        val account = identityFacade.findAccountByMemberId(memberId)
            ?: throw EntityNotFoundException("Compte introuvable pour le membre : $memberId")
        val member = memberFacade.findMember(memberId)
        return AccountViewDto(
            id = member.id,
            email = account.email,
            roles = account.roles.sortedBy { it.name },
            displayName = member.fullName(),
            hiker = member.toProfile()
        )
    }
}

class ListHikersImpl(
    private val identityFacade: IdentityFacade,
    private val memberFacade: MemberFacade
) : ListHikers {
    override fun listHikers(requestedBy: UUID): List<HikerAdminDto> {
        if (!identityFacade.isAdmin(requestedBy)) {
            throw DomainException("Opération réservée aux administrateurs du club.")
        }
        return memberFacade.listMembers()
            .sortedWith(compareBy({ it.lastName }, { it.firstName }))
            .map { member ->
                val roles = identityFacade.findAccountByMemberId(member.id)?.roles.orEmpty()
                HikerAdminDto(
                    id = member.id,
                    email = member.email,
                    firstName = member.firstName,
                    lastName = member.lastName,
                    phone = member.phone,
                    homeAddress = member.address.formatted(),
                    skillLevel = member.skillLevel,
                    membershipStatus = member.status,
                    emergencyContactName = member.emergencyContact.name,
                    emergencyContactPhone = member.emergencyContact.phone,
                    certificateNumber = member.leaderCertification?.certificationNumber,
                    certificationExpiresOn = member.leaderCertification?.expiresAt,
                    maxOrganizerLevel = member.leaderCertification?.maximumLevel,
                    roles = roles.sortedBy { it.name }
                )
            }
    }
}

private fun Member.toProfile(): HikerProfileDto = HikerProfileDto(
    id = id,
    firstName = firstName,
    lastName = lastName,
    phone = phone,
    homeAddress = address.formatted(),
    dateOfBirth = birthDate,
    emergencyContactName = emergencyContact.name,
    emergencyContactPhone = emergencyContact.phone,
    skillLevel = skillLevel,
    membershipStatus = status,
    certificateNumber = leaderCertification?.certificationNumber,
    certificationExpiresOn = leaderCertification?.expiresAt,
    maxOrganizerLevel = leaderCertification?.maximumLevel
)
