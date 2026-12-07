package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.CreateHikeDto
import java.util.UUID

interface CreateHike {
    fun createHike(command: CreateHikeDto): UUID
}
