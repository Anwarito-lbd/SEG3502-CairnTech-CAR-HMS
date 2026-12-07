package seg3102.carhms.infrastructure.scheduling

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import seg3102.carhms.application.usecases.ScheduledHikeMaintenance

/**
 * Planificateur de l'infrastructure : toutes les 5 minutes (configurable), ferme les randonnées dont la
 * date limite est passée (UC02) et envoie les rappels J-1 (UC09). Les mêmes commandes sont accessibles
 * manuellement depuis la page Administration (voir README).
 */
@Component
class HikeMaintenanceScheduler(private val maintenance: ScheduledHikeMaintenance) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(
        fixedDelayString = "\${carhms.scheduler.delay-ms:300000}",
        initialDelayString = "\${carhms.scheduler.initial-delay-ms:300000}"
    )
    fun tick() {
        val closed = maintenance.closeDueHikes()
        val reminders = maintenance.sendDueReminders()
        log.info(
            "Planificateur : {} randonnée(s) fermée(s), {} rappel(s) envoyé(s), {} échec(s)",
            closed.closedHikeIds.size,
            reminders.results.size,
            closed.failures.size + reminders.failures.size
        )
    }
}
