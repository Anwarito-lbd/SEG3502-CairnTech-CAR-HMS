package seg3102.carhms.application.services

import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import java.time.LocalDateTime

class WeatherServiceUnavailableException(message: String) : RuntimeException(message)

interface WeatherPort {
    fun forecast(meetingPoint: MeetingPoint, startDateTime: LocalDateTime): WeatherForecast
}
