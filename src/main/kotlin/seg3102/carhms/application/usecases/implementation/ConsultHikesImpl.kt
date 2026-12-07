package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.GeoPointDto
import seg3102.carhms.application.dtos.queries.HikeDetailDto
import seg3102.carhms.application.dtos.queries.HikeSummaryDto
import seg3102.carhms.application.dtos.queries.MyRegistrationDto
import seg3102.carhms.application.dtos.queries.ParticipantDto
import seg3102.carhms.application.services.TrailRouteCatalog
import seg3102.carhms.application.usecases.ConsultHikes
import seg3102.carhms.domain.common.EntityNotFoundException
import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import seg3102.carhms.domain.identity.facade.IdentityFacade
import seg3102.carhms.domain.member.facade.MemberFacade
import seg3102.carhms.domain.trail.facade.TrailFacade
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class ConsultHikesImpl(
    private val hikeFacade: HikeFacade,
    private val memberFacade: MemberFacade,
    private val trailFacade: TrailFacade,
    private val identityFacade: IdentityFacade,
    private val trailRouteCatalog: TrailRouteCatalog,
    private val clock: Clock
) : ConsultHikes {

    override fun detail(hikeId: UUID, viewerId: UUID?): HikeDetailDto {
        val hike = hikeFacade.getHike(hikeId)
        val administrator = viewerId != null && identityFacade.isAdmin(viewerId)
        val organizer = viewerId != null && viewerId == hike.hikeLeaderId
        val participant = viewerId != null && hike.registrations.any { it.memberId == viewerId }
        val publicCatalog = hike.status == HikeStatus.OPEN || hike.status == HikeStatus.FULL
        // Seules les randonnées ouvertes sont visibles sans lien avec la randonnée (confidentialité)
        if (!publicCatalog && !administrator && !organizer && !participant) {
            throw EntityNotFoundException("Randonnée introuvable : $hikeId")
        }
        val trail = trailFacade.getTrail(hike.trailId)
        val leader = memberFacade.findMember(hike.hikeLeaderId)
        val now = LocalDateTime.now(clock)
        val canCancel = (organizer || administrator) &&
            hike.status != HikeStatus.CANCELLED &&
            hike.status != HikeStatus.COMPLETED &&
            now.isBefore(hike.schedule.startDateTime)
        // Les noms des participants ne sont montrés qu'à l'organisateur et aux administrateurs
        val participants = if (organizer || administrator) {
            hike.registrations.sortedBy { it.registrationOrder }.map { reg ->
                ParticipantDto(reg.memberId, memberFacade.findMember(reg.memberId).fullName(), reg.status)
            }
        } else {
            null
        }
        return HikeDetailDto(
            id = hike.id,
            title = hike.title,
            description = hike.description,
            trailId = trail.nccId,
            trailName = trail.name,
            organizerId = hike.hikeLeaderId,
            organizerName = leader.fullName(),
            startDateTime = hike.schedule.startDateTime,
            plannedDurationMinutes = hike.schedule.duration.toMinutes(),
            registrationDeadline = hike.schedule.registrationDeadline,
            difficulty = hike.difficulty,
            capacity = hike.capacity.maximumParticipants,
            remainingSeats = hike.getAvailablePlaces(),
            status = hike.status,
            meetingLatitude = hike.meetingPoint.latitude,
            meetingLongitude = hike.meetingPoint.longitude,
            route = trailRouteCatalog.routeOf(trail.nccId).map { GeoPointDto(it.latitude, it.longitude) },
            viewerRegistration = viewerId?.let { hike.activeRegistrationOf(it)?.status },
            canCancelHike = canCancel,
            reminderSent = hike.reminderSentAt != null,
            participants = participants
        )
    }

    override fun mine(memberId: UUID): List<MyRegistrationDto> =
        hikeFacade.listHikes()
            .mapNotNull { hike ->
                val registration = hike.registrations
                    .filter { it.memberId == memberId }
                    .maxByOrNull { it.registrationOrder }
                    ?: return@mapNotNull null
                MyRegistrationDto(
                    hikeId = hike.id,
                    title = hike.title,
                    trailName = trailFacade.getTrail(hike.trailId).name,
                    startDateTime = hike.schedule.startDateTime,
                    status = registration.status,
                    hikeStatus = hike.status
                )
            }
            .sortedBy { it.startDateTime }

    override fun manageable(callerId: UUID): List<HikeSummaryDto> {
        val administrator = identityFacade.isAdmin(callerId)
        return hikeFacade.listHikes()
            .filter { administrator || it.hikeLeaderId == callerId }
            .sortedBy { it.schedule.startDateTime }
            .map { it.toSummary() }
    }

    private fun Hike.toSummary(): HikeSummaryDto {
        val trail = trailFacade.getTrail(trailId)
        return HikeSummaryDto(
            id = id,
            title = title,
            description = description,
            trailName = trail.name,
            organizerName = memberFacade.findMember(hikeLeaderId).fullName(),
            startDateTime = schedule.startDateTime,
            difficulty = difficulty,
            remainingSeats = getAvailablePlaces(),
            status = status,
            trailId = trail.nccId,
            meetingLatitude = meetingPoint.latitude,
            meetingLongitude = meetingPoint.longitude,
            registrationDeadline = schedule.registrationDeadline,
            capacity = capacity.maximumParticipants,
            reminderSent = reminderSentAt != null
        )
    }
}
