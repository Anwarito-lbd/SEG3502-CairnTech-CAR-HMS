package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.CreateHikeDto
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.domain.hike.facade.HikeFacade
import java.util.UUID

class CreateHikeImpl(
    private val hikeFacade: HikeFacade
) : CreateHike {
    override fun createHike(command: CreateHikeDto): UUID {
        throw UnsupportedOperationException("Cas d'utilisation CreateHike non encore implémenté (TDD).")
    }
}
