package seg3102.carhms.domain.notification.facade

import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import java.time.LocalDateTime
import java.util.UUID

data class ReminderDispatchSummary(
    val hikeId: UUID,
    val emailsSentCount: Int,
    val weatherWarningIncluded: Boolean,
    val weatherForecastSummary: String?
)

interface NotificationFacade {
    fun notifyConfirmationOrWaitlist(
        memberId: UUID,
        recipientEmail: String,
        hikeId: UUID,
        hikeTitle: String,
        confirmed: Boolean,
        waitlistPosition: Int?
    )

    fun notifyPromotion(
        memberId: UUID,
        recipientEmail: String,
        hikeId: UUID,
        hikeTitle: String
    )

    fun notifyWaitlistExpired(
        memberId: UUID,
        recipientEmail: String,
        hikeId: UUID,
        hikeTitle: String
    )

    fun notifyHikeCancellation(
        memberId: UUID,
        recipientEmail: String,
        hikeId: UUID,
        hikeTitle: String,
        reason: String
    )

    fun sendReminder(
        hikeId: UUID,
        hikeTitle: String,
        trailName: String,
        startDateTime: LocalDateTime,
        meetingPoint: MeetingPoint,
        participants: List<Pair<UUID, String>>
    ): ReminderDispatchSummary

    fun alertAdministrator(
        hikeId: UUID,
        hikeTitle: String,
        leaderName: String,
        adminId: UUID,
        adminEmail: String
    )

    fun notifySkillLevelWarning(
        memberId: UUID,
        recipientEmail: String,
        hikeId: UUID,
        hikeTitle: String
    )
}
