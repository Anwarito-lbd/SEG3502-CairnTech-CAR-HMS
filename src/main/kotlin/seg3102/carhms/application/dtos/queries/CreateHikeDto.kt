package seg3102.carhms.application.dtos.queries

import java.time.LocalDateTime
import java.util.UUID

data class CreateHikeDto(
    val organizerId: UUID,
    val trailId: String,
    val title: String,
    val description: String,
    val startDateTime: LocalDateTime,
    val plannedDurationMinutes: Int,
    val registrationDeadline: LocalDateTime,
    val capacity: Int,
    // Bonus carte : point de rassemblement choisi sur la carte (null = départ du sentier)
    val meetingPointLatitude: Double? = null,
    val meetingPointLongitude: Double? = null
)
