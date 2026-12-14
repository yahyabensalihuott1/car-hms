package seg3x02.carhms.domain.notification.facade.implementation

import seg3x02.carhms.domain.common.events.DomainEventEmitter
import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.notification.entities.Notification
import seg3x02.carhms.domain.notification.events.NotificationPrepared
import seg3x02.carhms.domain.notification.events.NotificationSent
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.notification.factories.NotificationFactory
import seg3x02.carhms.domain.notification.repositories.NotificationRepository
import seg3x02.carhms.domain.notification.services.MessageComposer
import seg3x02.carhms.domain.notification.valueobjects.HikeReminderDetails
import seg3x02.carhms.domain.notification.valueobjects.MessageContent
import seg3x02.carhms.domain.notification.valueobjects.NotificationType
import seg3x02.carhms.domain.notification.valueobjects.Recipient
import seg3x02.carhms.domain.weather.valueobjects.Forecast
import java.time.LocalDateTime
import java.util.UUID

class NotificationFacadeImpl(
    private val notificationFactory: NotificationFactory,
    private val notificationRepository: NotificationRepository,
    private val eventEmitter: DomainEventEmitter,
    private val composer: MessageComposer = MessageComposer()
) : NotificationFacade {

    override fun prepareSignUpConfirmation(to: Recipient, hikeTitle: String, now: LocalDateTime) =
        prepare(to, NotificationType.SIGN_UP_CONFIRMED, composer.signUpConfirmation(to, hikeTitle), now)

    override fun prepareWaitlistNotice(to: Recipient, hikeTitle: String, position: Int, now: LocalDateTime) =
        prepare(to, NotificationType.WAITLISTED, composer.waitlistNotice(to, hikeTitle, position), now)

    override fun preparePromotionNotice(to: Recipient, hikeTitle: String, now: LocalDateTime) =
        prepare(to, NotificationType.PROMOTED, composer.promotionNotice(to, hikeTitle), now)

    override fun prepareHikeCancellationNotice(to: Recipient, hikeTitle: String, reason: String, now: LocalDateTime) =
        prepare(to, NotificationType.HIKE_CANCELLED, composer.cancellationNotice(to, hikeTitle, reason), now)

    override fun prepareReminder(to: Recipient, details: HikeReminderDetails, forecast: Forecast?, now: LocalDateTime) =
        prepare(to, NotificationType.REMINDER, composer.reminder(to, details, forecast), now)

    override fun markSent(notificationId: UUID, now: LocalDateTime) {
        val notification = notificationRepository.find(notificationId)
            ?: throw BusinessRuleException("Notification inconnue")
        notification.markSent(now)
        notificationRepository.save(notification)
        eventEmitter.emit(NotificationSent(notificationId, now))
    }

    override fun unsentNotifications(): List<Notification> =
        notificationRepository.findUnsent().sortedBy { it.createdAt }

    private fun prepare(to: Recipient, type: NotificationType, content: MessageContent, now: LocalDateTime): Notification {
        val notification = notificationFactory.createNotification(to, type, content, now)
        notificationRepository.save(notification)
        eventEmitter.emit(NotificationPrepared(notification.id, to.hikerId, type, now))
        return notification
    }
}
