package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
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
    // Champs ajoutés au livrable 3 pour les écrans de gestion (facultatifs pour le catalogue public)
    val trailId: String? = null,
    val meetingLatitude: Double? = null,
    val meetingLongitude: Double? = null,
    val registrationDeadline: LocalDateTime? = null,
    val capacity: Int? = null,
    val reminderSent: Boolean = false
)
