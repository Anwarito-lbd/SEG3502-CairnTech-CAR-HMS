package seg3102.carhms.domain.hike.valueobjects

import seg3102.carhms.domain.hike.entities.Registration
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDate
import java.util.UUID

data class SignUpOutcome(
    val registration: Registration,
    val waitlistPosition: Int?,
    val hikeBecameFull: Boolean
)

data class CancelSignUpOutcome(
    val cancelledRegistration: Registration,
    val promotedRegistration: Registration?,
    val hikeReopened: Boolean
)

data class HikeFilter(
    val trailName: String? = null,
    val date: LocalDate? = null,
    val difficulty: DifficultyLevel? = null,
    val connectedMemberId: UUID? = null
)

data class HikeCatalogItem(
    val id: UUID,
    val title: String,
    val description: String,
    val trailName: String,
    val organizerName: String,
    val startDateTime: java.time.LocalDateTime,
    val difficulty: DifficultyLevel,
    val remainingSeats: Int,
    val status: HikeStatus,
    val trailId: UUID = UUID(0L, 0L),
    val organizerId: UUID = UUID(0L, 0L),
    val registrationDeadline: java.time.LocalDateTime = startDateTime.minusDays(1),
    val plannedDurationMinutes: Int = 120,
    val capacity: Int = remainingSeats,
    val meetingPointLatitude: Double = 0.0,
    val meetingPointLongitude: Double = 0.0,
    val trailRoute: List<seg3102.carhms.domain.trail.valueobjects.GeoCoordinates> = emptyList(),
    val trailSector: String = "Parc de la Gatineau",
    val trailSurface: seg3102.carhms.domain.trail.valueobjects.SurfaceType = seg3102.carhms.domain.trail.valueobjects.SurfaceType.NATURAL,
    val parkingInfo: String? = null,
    val closedBy: String? = null,
    val cancellationReason: String? = null,
    val reminderSentAt: java.time.LocalDateTime? = null
)
