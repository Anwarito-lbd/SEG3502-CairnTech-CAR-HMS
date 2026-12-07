package seg3102.carhms.application.usecases

import seg3102.carhms.application.dtos.queries.ReminderResultDto
import seg3102.carhms.application.dtos.queries.SendHikeReminderDto

interface SendHikeReminder {
    fun sendHikeReminder(command: SendHikeReminderDto): ReminderResultDto
}
