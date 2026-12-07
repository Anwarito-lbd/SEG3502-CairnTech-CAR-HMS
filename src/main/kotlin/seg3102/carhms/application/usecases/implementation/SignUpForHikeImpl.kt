package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.SignUpForHikeDto
import seg3102.carhms.application.dtos.queries.SignUpResultDto
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus

class SignUpForHikeImpl(
    private val hikeFacade: HikeFacade
) : SignUpForHike {
    override fun signUpForHike(command: SignUpForHikeDto): SignUpResultDto {
        val outcome = hikeFacade.signUpForHike(
            hikeId = command.hikeId,
            memberId = command.hikerId
        )
        val message = if (outcome.registration.status == RegistrationStatus.CONFIRMED) {
            "Inscription confirmée."
        } else {
            "Inscription placée en liste d'attente en position ${outcome.waitlistPosition}."
        }
        return SignUpResultDto(
            registrationId = outcome.registration.id,
            status = outcome.registration.status,
            waitlistPosition = outcome.waitlistPosition,
            message = message
        )
    }
}
