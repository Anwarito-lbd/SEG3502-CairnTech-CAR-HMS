package seg3102.carhms.application.dtos.queries

import java.util.UUID

data class CancelHikeDto(
    val hikeId: UUID,
    val cancelledBy: UUID,
    val reason: String
)
