package seg3102.carhms.application.dtos.queries

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

data class TrailUsageReportQueryDto(
    val trailId: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val requestedBy: UUID
)

data class TrailUsageReportDto(
    val trailId: UUID,
    val trailNccId: String,
    val trailName: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val totalHikesCount: Int,
    val totalParticipantsCount: Int,
    val cancelledHikesCount: Int,
    val activeOrClosedHikesCount: Int,
    val completedHikesCount: Int,
    val suspendedHikesCount: Int,
    val generatedAt: LocalDateTime
)
