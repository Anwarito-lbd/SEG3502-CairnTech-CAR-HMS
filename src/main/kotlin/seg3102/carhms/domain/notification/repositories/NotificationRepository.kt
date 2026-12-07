package seg3102.carhms.domain.notification.repositories

import seg3102.carhms.domain.notification.entities.Notification
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import java.util.UUID

interface NotificationRepository {
    fun save(notification: Notification): Notification
    fun findById(id: UUID): Notification?
    fun findByHikeIdAndType(hikeId: UUID, type: NotificationType): List<Notification>
    fun findAll(): List<Notification>
}
