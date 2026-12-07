package seg3102.carhms.application.dtos.queries

import java.util.UUID

data class CloseBatchDto(
    val closedHikeIds: List<UUID>,
    val failures: List<String>
)

data class ReminderBatchDto(
    val results: List<ReminderResultDto>,
    val failures: List<String>
)
