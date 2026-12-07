package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.CloseBatchDto
import seg3102.carhms.application.dtos.queries.ReminderBatchDto

/**
 * Déclenchement groupé de UC02 Fermer une randonnée et UC09 Envoyer un rappel.
 * Appelé par le planificateur de l'infrastructure et par l'action manuelle d'administration.
 */
interface ScheduledHikeMaintenance {
    fun closeDueHikes(): CloseBatchDto
    fun sendDueReminders(): ReminderBatchDto
}
