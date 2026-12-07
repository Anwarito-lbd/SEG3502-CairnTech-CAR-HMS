package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.RegisterCertificationDto
import seg3102.carhms.application.dtos.queries.UpdateHikerProfileDto
import seg3102.carhms.application.dtos.queries.UpdateMembershipStatusDto
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.member.facade.MemberFacade

class UpdateHikerImpl(
    private val memberFacade: MemberFacade,
    private val hikeFacade: HikeFacade
) : UpdateHiker {
    override fun updateHikerProfile(command: UpdateHikerProfileDto): Boolean {
        throw UnsupportedOperationException("Cas d'utilisation UpdateHiker.updateHikerProfile non encore implémenté (TDD).")
    }

    override fun updateMembershipStatus(command: UpdateMembershipStatusDto): Boolean {
        throw UnsupportedOperationException("Cas d'utilisation UpdateHiker.updateMembershipStatus non encore implémenté (TDD).")
    }

    override fun registerLeaderCertification(command: RegisterCertificationDto): Boolean {
        throw UnsupportedOperationException("Cas d'utilisation UpdateHiker.registerLeaderCertification non encore implémenté (TDD).")
    }
}
