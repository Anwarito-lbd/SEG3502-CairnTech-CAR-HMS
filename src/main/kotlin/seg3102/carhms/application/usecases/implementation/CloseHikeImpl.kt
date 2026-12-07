package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.CloseHikeDto
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.domain.hike.facade.HikeFacade

class CloseHikeImpl(
    private val hikeFacade: HikeFacade
) : CloseHike {
    override fun closeHike(command: CloseHikeDto): Boolean {
        throw UnsupportedOperationException("Cas d'utilisation CloseHike non encore implémenté (TDD).")
    }
}
