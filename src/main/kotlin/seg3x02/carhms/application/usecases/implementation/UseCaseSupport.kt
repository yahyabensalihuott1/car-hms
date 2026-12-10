package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hiker.entities.Hiker
import seg3x02.carhms.domain.notification.entities.Notification
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.notification.valueobjects.Recipient
import seg3x02.carhms.domain.registration.valueobjects.HikeOffering
import java.time.LocalDateTime

/**
 * Exécute une commande et traduit un refus du domaine (règle d'affaires violée ou
 * objet-valeur invalide) en résultat nul, que la commande retourne ensuite comme
 * null ou false, selon son interface du livrable 1.
 */
internal inline fun <T> attempt(block: () -> T): T? =
    try {
        block()
    } catch (e: BusinessRuleException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

internal fun refuse(reason: String): Nothing = throw BusinessRuleException(reason)

internal fun recipientOf(hiker: Hiker) = Recipient(hiker.id, hiker.email.value, hiker.name.firstName)

/** Traduction Randonnées → Inscriptions de ce que l'inscription doit savoir de la randonnée. */
internal fun offeringOf(hike: Hike, now: LocalDateTime) =
    HikeOffering(hike.id, hike.trail.difficulty, hike.capacity.value, hike.acceptsRegistrationChanges(now))

/** Envoie un courriel préparé par le domaine, puis le marque comme envoyé. */
internal fun deliver(
    notification: Notification,
    emailService: EmailService,
    notificationFacade: NotificationFacade,
    now: LocalDateTime
) {
    emailService.send(notification.recipient.email, notification.content.subject, notification.content.body)
    notificationFacade.markSent(notification.id, now)
}
