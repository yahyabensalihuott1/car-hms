package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.dtos.queries.CancelSignUpDto
import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.usecases.CancelSignUp
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hike.valueobjects.HikeStatus
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.registration.facade.RegistrationFacade
import java.time.Clock
import java.time.LocalDateTime

class CancelSignUpImpl(
    private val hikerFacade: HikerFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val notificationFacade: NotificationFacade,
    private val emailService: EmailService,
    private val clock: Clock
) : CancelSignUp {

    override fun cancelSignUp(cancellation: CancelSignUpDto): Boolean = attempt {
        val now = LocalDateTime.now(clock)
        val registration = registrationFacade.getRegistration(cancellation.registrationId) ?: refuse("Inscription inconnue")
        val hike = hikeFacade.getHike(registration.hikeId) ?: refuse("Randonnée inconnue")

        val outcome = registrationFacade.cancelRegistration(registration.id, cancellation.hikerId, offeringOf(hike, now), now)

        outcome.promoted?.let { promoted ->
            hikerFacade.getHiker(promoted.hikerId)?.let { hiker ->
                val notification = notificationFacade.preparePromotionNotice(recipientOf(hiker), hike.title, now)
                deliver(notification, emailService, notificationFacade, now)
            }
        }
        if (outcome.spotFreed && hike.status == HikeStatus.FULL) hikeFacade.reopen(hike.id, now)
        true
    } ?: false
}
