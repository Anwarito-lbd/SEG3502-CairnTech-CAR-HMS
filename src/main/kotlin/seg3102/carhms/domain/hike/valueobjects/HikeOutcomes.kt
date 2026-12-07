package seg3102.carhms.domain.hike.valueobjects

import seg3102.carhms.domain.hike.entities.Registration
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDate
import java.util.UUID

data class SignUpOutcome(
    val registration: Registration,
    val waitlistPosition: Int?,
    val hikeBecameFull: Boolean
)

data class CancelSignUpOutcome(
    val cancelledRegistration: Registration,
    val promotedRegistration: Registration?,
    val hikeReopened: Boolean
)

data class HikeFilter(
    val trailName: String? = null,
    val date: LocalDate? = null,
    val difficulty: DifficultyLevel? = null,
    val connectedMemberId: UUID? = null
)

data class HikeCatalogItem(
    val id: UUID,
    val title: String,
    val description: String,
    val trailName: String,
    val organizerName: String,
    val startDateTime: java.time.LocalDateTime,
    val difficulty: DifficultyLevel,
    val remainingSeats: Int,
    val status: HikeStatus
)
