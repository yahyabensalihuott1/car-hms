package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.dtos.queries.HikeCancelDto
import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.usecases.CancelHike
import seg3x02.carhms.domain.common.valueobjects.Actor
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.identity.facade.IdentityFacade
import seg3x02.carhms.domain.identity.valueobjects.Role
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.registration.facade.RegistrationFacade
import java.time.Clock
import java.time.LocalDateTime

class CancelHikeImpl(
    private val hikerFacade: HikerFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val identityFacade: IdentityFacade,
    private val notificationFacade: NotificationFacade,
    private val emailService: EmailService,
    private val clock: Clock
) : CancelHike {

    override fun cancelHike(cancellation: HikeCancelDto): Boolean = attempt {
        val now = LocalDateTime.now(clock)
        val hike = hikeFacade.getHike(cancellation.hikeId) ?: refuse("Randonnée inconnue")
        val allowed = hike.isOrganizedBy(cancellation.requesterId) ||
            identityFacade.hasRole(cancellation.requesterId, Role.ADMINISTRATOR)
        if (!allowed) refuse("Seuls l'organisateur et un administrateur peuvent annuler")

        hikeFacade.cancelHike(hike.id, Actor.user(cancellation.requesterId), cancellation.reason, now)

        registrationFacade.cancelAllForHike(hike.id, now).forEach { registration ->
            hikerFacade.getHiker(registration.hikerId)?.let { hiker ->
                val notification = notificationFacade.prepareHikeCancellationNotice(
                    recipientOf(hiker), hike.title, cancellation.reason, now
                )
                deliver(notification, emailService, notificationFacade, now)
            }
        }
        true
    } ?: false
}
