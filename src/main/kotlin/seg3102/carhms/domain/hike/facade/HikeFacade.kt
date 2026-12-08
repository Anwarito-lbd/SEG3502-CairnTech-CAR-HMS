package seg3102.carhms.domain.hike.facade

import seg3102.carhms.domain.hike.entities.Hike
import seg3102.carhms.domain.hike.valueobjects.CancelSignUpOutcome
import seg3102.carhms.domain.hike.valueobjects.CancellationReason
import seg3102.carhms.domain.hike.valueobjects.Capacity
import seg3102.carhms.domain.hike.valueobjects.HikeCatalogItem
import seg3102.carhms.domain.hike.valueobjects.HikeFilter
import seg3102.carhms.domain.hike.valueobjects.HikeSchedule
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.hike.valueobjects.SignUpOutcome
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.notification.facade.ReminderDispatchSummary
import java.time.LocalDate
import java.util.UUID

interface HikeFacade {
    fun createHike(
        hikeLeaderId: UUID,
        trailIdentifier: String,
        title: String,
        description: String,
        schedule: HikeSchedule,
        capacity: Capacity,
        meetingPoint: MeetingPoint? = null
    ): UUID

    fun closeHike(hikeId: UUID, actor: String): Boolean

    fun closeDueHikes(actor: String): List<UUID>

    fun signUpForHike(hikeId: UUID, memberId: UUID): SignUpOutcome

    fun cancelSignUp(hikeId: UUID, memberId: UUID): CancelSignUpOutcome

    fun cancelHike(hikeId: UUID, actorId: UUID, reason: CancellationReason): Boolean

    fun sendHikeReminder(hikeId: UUID): ReminderDispatchSummary

    fun sendHikeRemindersForDate(date: LocalDate): List<ReminderDispatchSummary>

    fun browseHikes(filter: HikeFilter): List<HikeCatalogItem>

    fun findAllHikes(): List<Hike>

    fun findHikesByTrailInPeriod(trailId: UUID, startDate: LocalDate, endDate: LocalDate): List<Hike>

    fun warnMemberIfRegisteredAboveLevel(memberId: UUID, newLevel: SkillLevel)

    fun getHike(hikeId: UUID): Hike
}
