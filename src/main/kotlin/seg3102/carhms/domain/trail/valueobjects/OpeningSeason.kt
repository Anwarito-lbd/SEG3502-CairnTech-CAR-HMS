package seg3102.carhms.domain.trail.valueobjects

import java.time.LocalDate
import java.time.MonthDay

data class OpeningSeason(
    val start: MonthDay,
    val end: MonthDay
) {
    fun contains(date: LocalDate): Boolean {
        val current = MonthDay.from(date)
        return if (!start.isAfter(end)) {
            !current.isBefore(start) && !current.isAfter(end)
        } else {
            // Saison à cheval sur le changement d'année (ex. 1er décembre au 31 mars)
            !current.isBefore(start) || !current.isAfter(end)
        }
    }

    companion object {
        val ALL_YEAR = OpeningSeason(MonthDay.of(1, 1), MonthDay.of(12, 31))
        val SUMMER = OpeningSeason(MonthDay.of(5, 1), MonthDay.of(10, 31))
        val WINTER = OpeningSeason(MonthDay.of(12, 1), MonthDay.of(3, 31))
    }
}
