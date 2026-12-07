package seg3102.carhms.application.usecases.implementation

import seg3102.carhms.application.dtos.queries.ReminderResultDto
import seg3102.carhms.application.dtos.queries.SendHikeReminderDto
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.domain.hike.facade.HikeFacade

class SendHikeReminderImpl(
    private val hikeFacade: HikeFacade
) : SendHikeReminder {
    override fun sendHikeReminder(command: SendHikeReminderDto): ReminderResultDto {
        val summary = hikeFacade.sendHikeReminder(command.hikeId)
        return ReminderResultDto(
            hikeId = summary.hikeId,
            emailsSentCount = summary.emailsSentCount,
            weatherWarningIncluded = summary.weatherWarningIncluded,
            weatherForecastSummary = summary.weatherForecastSummary
        )
    }
}
