package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import seg3102.carhms.domain.trail.valueobjects.SurfaceType
import java.time.LocalDateTime
import java.util.UUID

data class HikeSummaryDto(
    val id: UUID,
    val title: String,
    val description: String,
    val trailName: String,
    val organizerName: String,
    val startDateTime: LocalDateTime,
    val difficulty: DifficultyLevel,
    val remainingSeats: Int,
    val status: HikeStatus,
    val trailId: UUID = UUID(0L, 0L),
    val organizerId: UUID = UUID(0L, 0L),
    val registrationDeadline: LocalDateTime = startDateTime.minusDays(1),
    val plannedDurationMinutes: Int = 120,
    val capacity: Int = remainingSeats,
    val meetingPointLatitude: Double = 0.0,
    val meetingPointLongitude: Double = 0.0,
    val trailRoute: List<GeoPointDto> = emptyList(),
    val trailSector: String = "Parc de la Gatineau",
    val trailSurface: SurfaceType = SurfaceType.NATURAL,
    val parkingInfo: String? = null,
    val closedBy: String? = null,
    val cancellationReason: String? = null,
    val reminderSentAt: LocalDateTime? = null
)
