package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.CancelSignUpDto

interface CancelSignUp {
    fun cancelSignUp(command: CancelSignUpDto): Boolean
}
