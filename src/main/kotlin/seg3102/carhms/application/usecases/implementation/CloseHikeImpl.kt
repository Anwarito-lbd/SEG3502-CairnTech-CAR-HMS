package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.CloseHikeDto
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.domain.hike.facade.HikeFacade

class CloseHikeImpl(
    private val hikeFacade: HikeFacade
) : CloseHike {
    override fun closeHike(command: CloseHikeDto): Boolean =
        hikeFacade.closeHike(
            hikeId = command.hikeId,
            actor = command.closedBy
        )
}
