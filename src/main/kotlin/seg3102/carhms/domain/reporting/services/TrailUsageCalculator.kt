package seg3102.carhms.domain.reporting.services

import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.reporting.valueobjects.DateRange
import seg3102.carhms.domain.reporting.valueobjects.TrailUsageReport
import seg3102.carhms.domain.trail.entities.Trail
import java.time.LocalDateTime

class TrailUsageCalculator {

    fun calculate(
        trail: Trail,
        period: DateRange,
        hikes: List<Hike>,
        generatedAt: LocalDateTime
    ): TrailUsageReport {
        val matchingHikes = hikes.filter {
            it.trailId == trail.id && period.contains(it.schedule.startDateTime.toLocalDate())
        }
        val cancelledCount = matchingHikes.count { it.status == HikeStatus.CANCELLED }
        val completedCount = matchingHikes.count { it.status == HikeStatus.COMPLETED }
        val suspendedCount = matchingHikes.count { it.status == HikeStatus.SUSPENDED_NO_LEADER }
        val activeOrClosedCount = matchingHikes.count {
            it.status == HikeStatus.OPEN || it.status == HikeStatus.FULL || it.status == HikeStatus.CLOSED
        }
        val totalParticipants = matchingHikes
            .filter { it.status != HikeStatus.CANCELLED }
            .sumOf { it.confirmedRegistrations().size }

        return TrailUsageReport(
            trailId = trail.id,
            trailNccId = trail.nccId,
            trailName = trail.name,
            period = period,
            totalHikesCount = matchingHikes.size,
            totalParticipantsCount = totalParticipants,
            cancelledHikesCount = cancelledCount,
            activeOrClosedHikesCount = activeOrClosedCount,
            completedHikesCount = completedCount,
            suspendedHikesCount = suspendedCount,
            generatedAt = generatedAt
        )
    }
}
