package seg3x02.carhms.domain.notification.repositories

import seg3x02.carhms.domain.notification.entities.Notification
import java.util.UUID

interface NotificationRepository {
    fun find(id: UUID): Notification?
    fun save(notification: Notification): Notification
    fun findUnsent(): List<Notification>
}
