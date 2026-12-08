package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.TrailUsageReportDto
import seg3102.carhms.application.dtos.queries.TrailUsageReportQueryDto

interface GenerateTrailUsageReport {
    fun generateReport(query: TrailUsageReportQueryDto): TrailUsageReportDto
}
