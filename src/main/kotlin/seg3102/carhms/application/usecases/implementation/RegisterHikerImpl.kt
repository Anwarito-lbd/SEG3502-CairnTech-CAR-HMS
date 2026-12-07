package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.RegisterHikerDto
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.domain.member.facade.MemberFacade
import java.util.UUID

class RegisterHikerImpl(
    private val memberFacade: MemberFacade
) : RegisterHiker {
    override fun registerHiker(command: RegisterHikerDto): UUID {
        throw UnsupportedOperationException("Cas d'utilisation RegisterHiker non encore implémenté (TDD).")
    }
}
