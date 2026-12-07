package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.CancelSignUpDto
import seg3102.carhms.application.usecases.CancelSignUp
import seg3102.carhms.domain.hike.facade.HikeFacade

class CancelSignUpImpl(
    private val hikeFacade: HikeFacade
) : CancelSignUp {
    override fun cancelSignUp(command: CancelSignUpDto): Boolean {
        hikeFacade.cancelSignUp(
            hikeId = command.hikeId,
            memberId = command.hikerId
        )
        return true
    }
}
