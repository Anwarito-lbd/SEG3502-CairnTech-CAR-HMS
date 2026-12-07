package seg3102.carhms.application.dtos.queries

import java.util.UUID

data class ReminderResultDto(
    val hikeId: UUID,
    val emailsSentCount: Int,
    val weatherWarningIncluded: Boolean,
    val weatherForecastSummary: String? = null
)
