package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.ReminderResultDto
import seg3102.carhms.application.dtos.queries.SendHikeReminderDto
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.domain.hike.facade.HikeFacade

class SendHikeReminderImpl(
    private val hikeFacade: HikeFacade
) : SendHikeReminder {
    override fun sendHikeReminder(command: SendHikeReminderDto): ReminderResultDto {
        throw UnsupportedOperationException("Cas d'utilisation SendHikeReminder non encore implémenté (TDD).")
    }
}
