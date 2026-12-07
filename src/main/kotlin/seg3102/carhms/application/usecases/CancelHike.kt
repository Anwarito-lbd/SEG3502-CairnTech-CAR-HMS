package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.CancelHikeDto

interface CancelHike {
    fun cancelHike(command: CancelHikeDto): Boolean
}
