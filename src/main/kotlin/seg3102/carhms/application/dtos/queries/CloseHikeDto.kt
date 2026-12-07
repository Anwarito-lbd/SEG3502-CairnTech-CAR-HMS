package seg3102.carhms.application.dtos.queries

import java.util.UUID

data class CloseHikeDto(
    val hikeId: UUID,
    val closedBy: String = "SYSTEM_SCHEDULER"
)
