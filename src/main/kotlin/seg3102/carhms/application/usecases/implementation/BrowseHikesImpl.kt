package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.BrowseHikesQueryDto
import seg3102.carhms.application.dtos.queries.GeoPointDto
import seg3102.carhms.application.dtos.queries.HikeSummaryDto
import seg3102.carhms.application.usecases.BrowseHikes
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.HikeFilter

class BrowseHikesImpl(
    private val hikeFacade: HikeFacade
) : BrowseHikes {
    override fun browseHikes(query: BrowseHikesQueryDto): List<HikeSummaryDto> {
        val filter = HikeFilter(
            trailName = query.trailName,
            date = query.date,
            difficulty = query.difficulty,
            connectedMemberId = query.connectedHikerId
        )
        return hikeFacade.browseHikes(filter).map { item ->
            HikeSummaryDto(
                id = item.id,
                title = item.title,
                description = item.description,
                trailName = item.trailName,
                organizerName = item.organizerName,
                startDateTime = item.startDateTime,
                difficulty = item.difficulty,
                remainingSeats = item.remainingSeats,
                status = item.status,
                trailId = item.trailId,
                organizerId = item.organizerId,
                registrationDeadline = item.registrationDeadline,
                plannedDurationMinutes = item.plannedDurationMinutes,
                capacity = item.capacity,
                meetingPointLatitude = item.meetingPointLatitude,
                meetingPointLongitude = item.meetingPointLongitude,
                trailRoute = item.trailRoute.map { GeoPointDto(it.latitude, it.longitude) },
                trailSector = item.trailSector,
                trailSurface = item.trailSurface,
                parkingInfo = item.parkingInfo,
                closedBy = item.closedBy,
                cancellationReason = item.cancellationReason,
                reminderSentAt = item.reminderSentAt
            )
        }
    }
}
