package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.CreateHikeDto
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import java.time.Duration
import java.util.UUID

class CreateHikeImpl(
    private val hikeFacade: HikeFacade
) : CreateHike {
    override fun createHike(command: CreateHikeDto): UUID {
        val customMeetingPoint = if (command.meetingPointLatitude != null && command.meetingPointLongitude != null) {
            MeetingPoint(command.meetingPointLatitude, command.meetingPointLongitude)
        } else {
            null
        }
        return hikeFacade.createHike(
            hikeLeaderId = command.organizerId,
            trailIdentifier = command.trailId,
            title = command.title,
            description = command.description,
            schedule = HikeSchedule(
                startDateTime = command.startDateTime,
                registrationDeadline = command.registrationDeadline,
                duration = Duration.ofMinutes(command.plannedDurationMinutes.toLong())
            ),
            capacity = Capacity(command.capacity),
            meetingPoint = customMeetingPoint
        )
    }
}
