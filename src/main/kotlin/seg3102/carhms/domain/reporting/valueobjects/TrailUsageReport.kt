package seg3102.carhms.domain.reporting.valueobjects

import java.time.LocalDateTime
import java.util.UUID

data class TrailUsageReport(
    val trailId: UUID,
    val trailNccId: String,
    val trailName: String,
    val period: DateRange,
    val totalHikesCount: Int,
    val totalParticipantsCount: Int,
    val cancelledHikesCount: Int,
    val activeOrClosedHikesCount: Int,
    val completedHikesCount: Int,
    val suspendedHikesCount: Int,
    val generatedAt: LocalDateTime
)
