package seg3x02.carhms.domain.notification.entities

import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.notification.valueobjects.MessageContent
import seg3x02.carhms.domain.notification.valueobjects.NotificationType
import seg3x02.carhms.domain.notification.valueobjects.Recipient
import java.time.LocalDateTime
import java.util.UUID

/** Racine de l'agrégat Notification : un courriel préparé pour un randonneur. */
class Notification(
    val id: UUID,
    val recipient: Recipient,
    val type: NotificationType,
    val content: MessageContent,
    val createdAt: LocalDateTime,
    sentAt: LocalDateTime? = null
) {
    var sentAt = sentAt; private set

    fun markSent(now: LocalDateTime) {
        if (sentAt != null) throw BusinessRuleException("Notification déjà envoyée")
        sentAt = now
    }
}
