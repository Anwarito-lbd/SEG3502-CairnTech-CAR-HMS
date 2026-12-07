package seg3102.carhms.application.dtos.queries

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

data class TrailUsageReportQueryDto(
    val trailId: String,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val requestedBy: UUID
)

data class TrailUsageReportDto(
    val trailId: String,
    val trailName: String,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val plannedHikes: Int,
    val totalParticipants: Int,
    val cancelledHikes: Int,
    val generatedAt: LocalDateTime
)
