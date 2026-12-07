package seg3102.carhms.application.dtos.queries

import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDate
import java.util.UUID

data class BrowseHikesQueryDto(
    val trailName: String? = null,
    val date: LocalDate? = null,
    val difficulty: DifficultyLevel? = null,
    val connectedHikerId: UUID? = null
)
