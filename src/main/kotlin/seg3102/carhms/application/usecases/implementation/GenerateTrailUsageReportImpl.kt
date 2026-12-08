package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.TrailUsageReportDto
import seg3102.carhms.application.dtos.queries.TrailUsageReportQueryDto
import seg3102.carhms.application.usecases.GenerateTrailUsageReport
import seg3102.carhms.domain.reporting.facade.ReportingFacade
import seg3102.carhms.domain.reporting.valueobjects.DateRange

class GenerateTrailUsageReportImpl(
    private val reportingFacade: ReportingFacade
) : GenerateTrailUsageReport {
    override fun generateReport(query: TrailUsageReportQueryDto): TrailUsageReportDto {
        val report = reportingFacade.generateTrailUsageReport(
            trailIdentifier = query.trailId,
            period = DateRange(query.startDate, query.endDate),
            requestedBy = query.requestedBy
        )
        return TrailUsageReportDto(
            trailId = report.trailId,
            trailNccId = report.trailNccId,
            trailName = report.trailName,
            startDate = report.period.startDate,
            endDate = report.period.endDate,
            totalHikesCount = report.totalHikesCount,
            totalParticipantsCount = report.totalParticipantsCount,
            cancelledHikesCount = report.cancelledHikesCount,
            activeOrClosedHikesCount = report.activeOrClosedHikesCount,
            completedHikesCount = report.completedHikesCount,
            suspendedHikesCount = report.suspendedHikesCount,
            generatedAt = report.generatedAt
        )
    }
}
