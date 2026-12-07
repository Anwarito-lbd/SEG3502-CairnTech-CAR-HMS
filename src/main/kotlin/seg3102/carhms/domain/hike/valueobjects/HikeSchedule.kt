package seg3102.carhms.domain.hike.valueobjects

import seg3102.carhms.domain.common.DomainException
import java.time.Duration
import java.time.LocalDateTime

data class HikeSchedule(
    val startDateTime: LocalDateTime,
    val registrationDeadline: LocalDateTime,
    val duration: Duration
) {
    init {
        if (duration.isZero || duration.isNegative) {
            throw DomainException("La durée prévue de la randonnée doit être strictement positive.")
        }
        if (!registrationDeadline.isBefore(startDateTime)) {
            throw DomainException("La date limite d'inscription doit précéder strictement la date de début de la randonnée.")
        }
        val earliestAllowedDeadline = startDateTime.minusDays(14)
        if (registrationDeadline.isBefore(earliestAllowedDeadline)) {
            throw DomainException("La date limite d'inscription ne peut pas précéder de plus de 2 semaines la date de la randonnée.")
        }
    }

    fun isDeadlinePassed(now: LocalDateTime): Boolean = !now.isBefore(registrationDeadline)
}
