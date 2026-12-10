package seg3x02.carhms.domain.notification.factories

import seg3x02.carhms.domain.notification.entities.Notification
import seg3x02.carhms.domain.notification.valueobjects.MessageContent
import seg3x02.carhms.domain.notification.valueobjects.NotificationType
import seg3x02.carhms.domain.notification.valueobjects.Recipient
import java.time.LocalDateTime

interface NotificationFactory {
    fun createNotification(
        recipient: Recipient,
        type: NotificationType,
        content: MessageContent,
        now: LocalDateTime
    ): Notification
}
