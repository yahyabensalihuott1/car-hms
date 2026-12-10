package seg3x02.carhms.domain.notification.events

import seg3x02.carhms.domain.common.events.DomainEvent
import seg3x02.carhms.domain.notification.valueobjects.NotificationType
import java.time.LocalDateTime
import java.util.UUID

data class NotificationPrepared(
    val notificationId: UUID,
    val recipientId: UUID,
    val type: NotificationType,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class NotificationSent(
    val notificationId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent
