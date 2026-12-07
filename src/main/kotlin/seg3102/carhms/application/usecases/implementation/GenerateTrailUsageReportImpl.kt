package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.TrailUsageReportDto
import seg3102.carhms.application.dtos.queries.TrailUsageReportQueryDto
import seg3102.carhms.application.usecases.GenerateTrailUsageReport
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.trail.facade.TrailFacade
import java.time.Clock
import java.time.LocalDateTime

/** UC12 : lecture seule sur les randonnées persistées ; aucune donnée d'origine n'est modifiée. */
class GenerateTrailUsageReportImpl(
    private val identityFacade: IdentityFacade,
    private val trailFacade: TrailFacade,
    private val hikeFacade: HikeFacade,
    private val clock: Clock
) : GenerateTrailUsageReport {
    override fun generate(query: TrailUsageReportQueryDto): TrailUsageReportDto {
        if (!identityFacade.isAdmin(query.requestedBy)) {
            throw DomainException("Seul un administrateur peut générer le rapport d'utilisation des sentiers.")
        }
        if (query.periodEnd.isBefore(query.periodStart)) {
            throw DomainException("La date de fin de la période doit suivre la date de début.")
        }
        val trail = trailFacade.getTrailByIdentifier(query.trailId)
        val hikes = hikeFacade.listHikes().filter { hike ->
            val date = hike.schedule.startDateTime.toLocalDate()
            hike.trailId == trail.id && !date.isBefore(query.periodStart) && !date.isAfter(query.periodEnd)
        }
        val cancelled = hikes.count { it.status == HikeStatus.CANCELLED }
        val participants = hikes
            .filter { it.status != HikeStatus.CANCELLED }
            .sumOf { it.confirmedRegistrations().size }
        return TrailUsageReportDto(
            trailId = trail.nccId,
            trailName = trail.name,
            periodStart = query.periodStart,
            periodEnd = query.periodEnd,
            plannedHikes = hikes.size,
            totalParticipants = participants,
            cancelledHikes = cancelled,
            generatedAt = LocalDateTime.now(clock)
        )
    }
}
