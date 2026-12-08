package seg3102.carhms.domain.reporting.valueobjects

import seg3102.carhms.domain.common.DomainException
import java.time.LocalDate

data class DateRange(
    val startDate: LocalDate,
    val endDate: LocalDate
) {
    init {
        if (endDate.isBefore(startDate)) {
            throw DomainException("La date de fin ($endDate) ne peut pas précéder la date de début ($startDate).")
        }
    }

    fun contains(date: LocalDate): Boolean =
        !date.isBefore(startDate) && !date.isAfter(endDate)
}
