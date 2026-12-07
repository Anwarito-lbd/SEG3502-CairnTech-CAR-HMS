package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.SignUpForHikeDto
import seg3102.carhms.application.dtos.queries.SignUpResultDto

interface SignUpForHike {
    fun signUpForHike(command: SignUpForHikeDto): SignUpResultDto
}
