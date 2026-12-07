package seg3102.carhms.domain.notification.factories

import seg3102.carhms.domain.notification.entities.Notification
import seg3102.carhms.domain.notification.valueobjects.EmailMessage
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import java.time.LocalDateTime
import java.util.UUID

interface NotificationFactory {
    fun create(
        recipientId: UUID,
        hikeId: UUID?,
        type: NotificationType,
        emailMessage: EmailMessage,
        weatherForecast: WeatherForecast? = null,
        createdAt: LocalDateTime
    ): Notification
}
