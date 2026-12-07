package seg3102.carhms.application.dtos.queries

import java.util.UUID

data class CancelSignUpDto(
    val hikerId: UUID,
    val hikeId: UUID
)
