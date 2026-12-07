package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.SignUpForHikeDto
import seg3102.carhms.application.dtos.queries.SignUpResultDto
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.domain.hike.facade.HikeFacade

class SignUpForHikeImpl(
    private val hikeFacade: HikeFacade
) : SignUpForHike {
    override fun signUpForHike(command: SignUpForHikeDto): SignUpResultDto {
        throw UnsupportedOperationException("Cas d'utilisation SignUpForHike non encore implémenté (TDD).")
    }
}
