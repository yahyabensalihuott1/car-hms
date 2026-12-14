package seg3x02.carhms.domain.notification.facade

import seg3x02.carhms.domain.notification.entities.Notification
import seg3x02.carhms.domain.notification.valueobjects.HikeReminderDetails
import seg3x02.carhms.domain.notification.valueobjects.Recipient
import seg3x02.carhms.domain.weather.valueobjects.Forecast
import java.time.LocalDateTime
import java.util.UUID

/**
 * Opérations du sous-domaine Notifications. La façade prépare et consigne les courriels ;
 * l'envoi technique est fait par la couche application (application.services.EmailService).
 */
interface NotificationFacade {
    fun prepareSignUpConfirmation(to: Recipient, hikeTitle: String, now: LocalDateTime): Notification
    fun prepareWaitlistNotice(to: Recipient, hikeTitle: String, position: Int, now: LocalDateTime): Notification
    fun preparePromotionNotice(to: Recipient, hikeTitle: String, now: LocalDateTime): Notification
    fun prepareHikeCancellationNotice(to: Recipient, hikeTitle: String, reason: String, now: LocalDateTime): Notification
    fun prepareReminder(to: Recipient, details: HikeReminderDetails, forecast: Forecast?, now: LocalDateTime): Notification
    fun markSent(notificationId: UUID, now: LocalDateTime)

    /** Courriels préparés dont l'envoi a échoué (file de réessai, H22). */
    fun unsentNotifications(): List<Notification>
}
