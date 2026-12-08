package seg3102.carhms.domain.reporting.facade

import seg3102.carhms.domain.reporting.valueobjects.DateRange
import seg3102.carhms.domain.reporting.valueobjects.TrailUsageReport
import java.util.UUID

interface ReportingFacade {
    fun generateTrailUsageReport(
        trailIdentifier: String,
        period: DateRange,
        requestedBy: UUID
    ): TrailUsageReport
}
