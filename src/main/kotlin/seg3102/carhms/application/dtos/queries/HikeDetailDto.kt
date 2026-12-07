package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.hike.valueobjects.RegistrationStatus
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDateTime
import java.util.UUID

data class GeoPointDto(
    val latitude: Double,
    val longitude: Double
)

data class ParticipantDto(
    val hikerId: UUID,
    val name: String,
    val status: RegistrationStatus
)

data class HikeDetailDto(
    val id: UUID,
    val title: String,
    val description: String,
    val trailId: String,
    val trailName: String,
    val organizerId: UUID,
    val organizerName: String,
    val startDateTime: LocalDateTime,
    val plannedDurationMinutes: Long,
    val registrationDeadline: LocalDateTime,
    val difficulty: DifficultyLevel,
    val capacity: Int,
    val remainingSeats: Int,
    val status: HikeStatus,
    val meetingLatitude: Double,
    val meetingLongitude: Double,
    val route: List<GeoPointDto>,
    val viewerRegistration: RegistrationStatus?,
    val canCancelHike: Boolean,
    val reminderSent: Boolean,
    val participants: List<ParticipantDto>?
)

data class MyRegistrationDto(
    val hikeId: UUID,
    val title: String,
    val trailName: String,
    val startDateTime: LocalDateTime,
    val status: RegistrationStatus,
    val hikeStatus: HikeStatus
)
