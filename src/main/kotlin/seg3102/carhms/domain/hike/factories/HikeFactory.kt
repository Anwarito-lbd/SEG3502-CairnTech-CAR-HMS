package seg3102.carhms.domain.hike.factories

import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.trail.entities.Trail
import java.util.UUID

interface HikeFactory {
    fun create(
        hikeLeaderId: UUID,
        trail: Trail,
        title: String,
        description: String,
        schedule: HikeSchedule,
        capacity: Capacity,
        meetingPoint: MeetingPoint
    ): Hike
}
