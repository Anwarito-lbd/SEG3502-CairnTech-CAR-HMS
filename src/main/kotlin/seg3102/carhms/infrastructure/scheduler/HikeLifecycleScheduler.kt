package seg3102.carhms.infrastructure.scheduler

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import seg3102.carhms.application.usecases.RunScheduledJobs
import java.time.Clock
import java.time.LocalDate

@Component
class HikeLifecycleScheduler(
    private val runScheduledJobs: RunScheduledJobs,
    private val clock: Clock
) {
    private val logger = LoggerFactory.getLogger(HikeLifecycleScheduler::class.java)

    /**
     * UC02 — Fermer une randonnée : vérifie périodiquement les randonnées dont l'échéance est dépassée.
     */
    @Scheduled(cron = "\${carhms.scheduler.close-cron:0 */15 * * * *}", zone = "America/Toronto")
    fun closeExpiredHikes() {
        val result = runScheduledJobs.closeDueHikes("SYSTEM_SCHEDULER")
        if (result.closedCount > 0) {
            logger.info("[SCHEDULER-UC02] {} randonnée(s) fermée(s) automatiquement.", result.closedCount)
        }
    }

    /**
     * UC09 — Envoyer un rappel de randonnée : exécution quotidienne J-1 à 8 h (America/Toronto).
     */
    @Scheduled(cron = "\${carhms.scheduler.reminder-cron:0 0 8 * * *}", zone = "America/Toronto")
    fun sendDailyHikeReminders() {
        val today = LocalDate.now(clock)
        val result = runScheduledJobs.sendRemindersForDate(today)
        if (result.processedHikesCount > 0) {
            logger.info("[SCHEDULER-UC09] {} rappel(s) J-1 traité(s) pour la date {}.", result.processedHikesCount, today)
        }
    }
}
