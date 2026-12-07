package seg3102.carhms.domain.notification.entities

import seg3102.carhms.domain.notification.valueobjects.EmailMessage
import seg3102.carhms.domain.notification.valueobjects.NotificationStatus
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import java.time.LocalDateTime
import java.util.UUID

class Notification(
    val id: UUID,
    val recipientId: UUID,
    val hikeId: UUID?,
    val type: NotificationType,
    val emailMessage: EmailMessage,
    val weatherForecast: WeatherForecast? = null,
    val createdAt: LocalDateTime,
    status: NotificationStatus = NotificationStatus.PENDING,
    sentAt: LocalDateTime? = null
) {
    var status: NotificationStatus = status
        private set

    var sentAt: LocalDateTime? = sentAt
        private set

    fun markAsSent(sentTime: LocalDateTime = LocalDateTime.now()) {
        status = NotificationStatus.SENT
        sentAt = sentTime
    }

    fun markAsFailed() {
        status = NotificationStatus.FAILED
    }
}
