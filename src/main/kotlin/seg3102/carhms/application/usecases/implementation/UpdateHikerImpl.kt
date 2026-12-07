package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.RegisterCertificationDto
import seg3102.carhms.application.dtos.queries.UpdateHikerProfileDto
import seg3102.carhms.application.dtos.queries.UpdateMembershipStatusDto
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.member.facade.MemberFacade
import seg3102.carhms.domain.member.valueobjects.Address
import seg3102.carhms.domain.member.valueobjects.EmergencyContact

class UpdateHikerImpl(
    private val memberFacade: MemberFacade,
    private val hikeFacade: HikeFacade
) : UpdateHiker {

    override fun updateHikerProfile(command: UpdateHikerProfileDto): Boolean {
        val previousLevel = memberFacade.getSkillLevel(command.hikerId)
        val updated = memberFacade.updateProfile(
            memberId = command.hikerId,
            firstName = command.firstName,
            lastName = command.lastName,
            phone = command.phone,
            address = Address.parse(command.homeAddress),
            emergencyContact = EmergencyContact(
                name = command.emergencyContactName,
                phone = command.emergencyContactPhone
            ),
            skillLevel = command.skillLevel
        )
        if (updated && command.skillLevel.rank < previousLevel.rank) {
            hikeFacade.warnMemberIfRegisteredAboveLevel(command.hikerId, command.skillLevel)
        }
        return updated
    }

    override fun updateMembershipStatus(command: UpdateMembershipStatusDto): Boolean =
        memberFacade.updateMembershipStatus(
            memberId = command.hikerId,
            newStatus = command.status,
            updatedBy = command.updatedBy
        )

    override fun registerLeaderCertification(command: RegisterCertificationDto): Boolean =
        memberFacade.assignLeaderCertification(
            memberId = command.hikerId,
            certificationNumber = command.certificateNumber,
            issuedAt = command.issueDate,
            expiresAt = command.expirationDate,
            maximumLevel = command.maxOrganizerLevel,
            approvedBy = command.approvedBy
        )
}
