package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.CancelHikeDto
import seg3102.carhms.application.usecases.CancelHike
import seg3102.carhms.domain.hike.facade.HikeFacade

class CancelHikeImpl(
    private val hikeFacade: HikeFacade
) : CancelHike {
    override fun cancelHike(command: CancelHikeDto): Boolean {
        throw UnsupportedOperationException("Cas d'utilisation CancelHike non encore implémenté (TDD).")
    }
}
