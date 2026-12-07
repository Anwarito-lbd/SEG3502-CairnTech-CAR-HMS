package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.CloseBatchDto
import seg3102.carhms.application.dtos.queries.CloseHikeDto
import seg3102.carhms.application.dtos.queries.ReminderBatchDto
import seg3102.carhms.application.dtos.queries.ReminderResultDto
import seg3102.carhms.application.dtos.queries.SendHikeReminderDto
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.application.usecases.ScheduledHikeMaintenance
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.valueobjects.HikeStatus
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * Sélectionne les randonnées échues et délègue chaque fermeture (UC02) et chaque rappel (UC09)
 * aux cas d'utilisation existants, une randonnée à la fois, pour qu'un échec n'arrête pas les autres.
 */
class ScheduledHikeMaintenanceImpl(
    private val hikeFacade: HikeFacade,
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
    private val clock: Clock
) : ScheduledHikeMaintenance {

    override fun closeDueHikes(): CloseBatchDto {
        val now = LocalDateTime.now(clock)
        val due = hikeFacade.listHikes().filter {
            (it.status == HikeStatus.OPEN || it.status == HikeStatus.FULL) && it.schedule.isDeadlinePassed(now)
        }
        val closed = mutableListOf<UUID>()
        val failures = mutableListOf<String>()
        for (hike in due) {
            try {
                closeHike.closeHike(CloseHikeDto(hikeId = hike.id, closedBy = SCHEDULER))
                closed.add(hike.id)
            } catch (ex: DomainException) {
                failures.add("${hike.title} : ${ex.message}")
            }
        }
        return CloseBatchDto(closed, failures)
    }

    override fun sendDueReminders(): ReminderBatchDto {
        val tomorrow = LocalDate.now(clock).plusDays(1)
        val due = hikeFacade.listHikes().filter {
            it.schedule.startDateTime.toLocalDate() == tomorrow &&
                it.reminderSentAt == null &&
                it.status != HikeStatus.CANCELLED &&
                it.status != HikeStatus.SUSPENDED_NO_LEADER
        }
        val results = mutableListOf<ReminderResultDto>()
        val failures = mutableListOf<String>()
        for (hike in due) {
            try {
                results.add(sendHikeReminder.sendHikeReminder(SendHikeReminderDto(hike.id)))
            } catch (ex: DomainException) {
                failures.add("${hike.title} : ${ex.message}")
            }
        }
        return ReminderBatchDto(results, failures)
    }

    companion object {
        const val SCHEDULER = "SYSTEM_SCHEDULER"
    }
}
