package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.dtos.responses.GeoPointDto
import seg3x02.carhms.application.dtos.responses.HikeSummaryDto
import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.usecases.UseCaseOutcome
import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.common.valueobjects.GeoPoint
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
 * null ou false, selon son interface du livrable 1. La raison du refus est conservée
 * dans [UseCaseOutcome] pour l'adaptateur Web.
 */
internal inline fun <T> attempt(block: () -> T): T? {
    UseCaseOutcome.clear()
    return try {
        block()
    } catch (e: BusinessRuleException) {
        UseCaseOutcome.refused(e.message)
        null
    } catch (e: IllegalArgumentException) {
        UseCaseOutcome.refused(e.message)
        null
    }
}

internal fun refuse(reason: String): Nothing = throw BusinessRuleException(reason)

internal fun recipientOf(hiker: Hiker) = Recipient(hiker.id, hiker.email.value, hiker.name.firstName)

/** Traduction Randonnées → Inscriptions de ce que l'inscription doit savoir de la randonnée. */
internal fun offeringOf(hike: Hike, now: LocalDateTime) =
    HikeOffering(hike.id, hike.trail.difficulty, hike.capacity.value, hike.acceptsRegistrationChanges(now), hike.organizerId)

internal fun GeoPoint.toDto() = GeoPointDto(latitude, longitude)

private val notificationLog: System.Logger = System.getLogger("seg3x02.carhms.notifications")

/**
 * Envoie un courriel préparé par le domaine, puis le marque comme envoyé.
 * Si le service de courriel est indisponible, l'opération n'échoue pas : la notification
 * reste non envoyée et sera réessayée par le planificateur (H22).
 */
internal fun deliver(
    notification: Notification,
    emailService: EmailService,
    notificationFacade: NotificationFacade,
    now: LocalDateTime
) {
    try {
        emailService.send(notification.recipient.email, notification.content.subject, notification.content.body)
        notificationFacade.markSent(notification.id, now)
    } catch (e: RuntimeException) {
        notificationLog.log(System.Logger.Level.WARNING, "Courriel ${notification.id} non envoyé, mis en file : ${e.message}")
    }
}

/** Résumé d'une randonnée pour les listes. */
internal fun summaryOf(hike: Hike, organizerName: String, confirmed: Int) = HikeSummaryDto(
    hikeId = hike.id,
    title = hike.title,
    trailName = hike.trail.name,
    difficulty = hike.trail.difficulty.name,
    startDateTime = hike.schedule.start,
    startingPoint = hike.trail.startingPoint,
    organizerName = organizerName,
    status = hike.status.name,
    remainingSpots = (hike.capacity.value - confirmed).coerceAtLeast(0)
)
