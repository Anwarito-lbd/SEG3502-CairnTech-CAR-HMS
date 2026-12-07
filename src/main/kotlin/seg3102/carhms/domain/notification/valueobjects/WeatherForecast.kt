package seg3102.carhms.domain.notification.valueobjects

import java.time.LocalDateTime

data class WeatherForecast(
    val forecastAt: LocalDateTime,
    val rainExpected: Boolean,
    val snowExpected: Boolean,
    val summary: String = ""
) {
    fun hasWarning(): Boolean = rainExpected || snowExpected
}
