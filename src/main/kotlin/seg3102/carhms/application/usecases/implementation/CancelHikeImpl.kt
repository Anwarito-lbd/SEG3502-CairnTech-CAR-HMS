package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.CancelHikeDto
import seg3102.carhms.application.usecases.CancelHike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.CancellationReason

class CancelHikeImpl(
    private val hikeFacade: HikeFacade
) : CancelHike {
    override fun cancelHike(command: CancelHikeDto): Boolean =
        hikeFacade.cancelHike(
            hikeId = command.hikeId,
            actorId = command.cancelledBy,
            reason = CancellationReason(command.reason)
        )
}
