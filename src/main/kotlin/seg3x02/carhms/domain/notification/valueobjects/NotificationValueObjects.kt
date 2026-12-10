package seg3x02.carhms.domain.notification.valueobjects

import java.time.LocalDateTime
import java.util.UUID

enum class NotificationType { SIGN_UP_CONFIRMED, WAITLISTED, PROMOTED, HIKE_CANCELLED, REMINDER }

data class Recipient(val hikerId: UUID, val email: String, val name: String)

data class MessageContent(val subject: String, val body: String, val weatherWarning: Boolean = false)

/** Informations d'une randonnée nécessaires à un rappel. */
data class HikeReminderDetails(
    val title: String,
    val start: LocalDateTime,
    val trailName: String,
    val startingPoint: String
)
