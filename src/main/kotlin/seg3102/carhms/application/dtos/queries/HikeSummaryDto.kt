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
    val status: HikeStatus
)
