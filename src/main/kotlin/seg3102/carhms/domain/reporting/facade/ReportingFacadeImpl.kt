package seg3102.carhms.domain.reporting.facade

import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.reporting.services.TrailUsageCalculator
import seg3102.carhms.domain.reporting.valueobjects.DateRange
import seg3102.carhms.domain.reporting.valueobjects.TrailUsageReport
import seg3102.carhms.domain.trail.facade.TrailFacade
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class ReportingFacadeImpl(
    private val trailFacade: TrailFacade,
    private val hikeFacade: HikeFacade,
    private val identityFacade: IdentityFacade,
    private val calculator: TrailUsageCalculator,
    private val clock: Clock
) : ReportingFacade {

    override fun generateTrailUsageReport(
        trailIdentifier: String,
        period: DateRange,
        requestedBy: UUID
    ): TrailUsageReport {
        if (!identityFacade.isAdmin(requestedBy)) {
            throw DomainException("Seul un administrateur peut générer un rapport d'utilisation des sentiers.")
        }
        val trail = trailFacade.getTrailByIdentifier(trailIdentifier)
        val hikes = hikeFacade.findHikesByTrailInPeriod(trail.id, period.startDate, period.endDate)
        return calculator.calculate(
            trail = trail,
            period = period,
            hikes = hikes,
            generatedAt = LocalDateTime.now(clock)
        )
    }
}
