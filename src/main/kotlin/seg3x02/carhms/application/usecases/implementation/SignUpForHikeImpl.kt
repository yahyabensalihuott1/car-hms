package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.dtos.queries.SignUpDto
import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.usecases.SignUpForHike
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.registration.facade.RegistrationFacade
import seg3x02.carhms.domain.registration.valueobjects.ParticipantProfile
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class SignUpForHikeImpl(
    private val hikerFacade: HikerFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val notificationFacade: NotificationFacade,
    private val emailService: EmailService,
    private val clock: Clock
) : SignUpForHike {

    override fun signUpForHike(signUp: SignUpDto): UUID? = attempt {
        val now = LocalDateTime.now(clock)
        val hiker = hikerFacade.getHiker(signUp.hikerId) ?: refuse("Randonneur inconnu")
        val hike = hikeFacade.getHike(signUp.hikeId) ?: refuse("Randonnée inconnue")

        val outcome = registrationFacade.signUp(
            ParticipantProfile(hiker.id, hiker.isActiveMember, hiker.skillLevel), offeringOf(hike, now), now
        )
        if (outcome.hikeBecameFull) hikeFacade.markFull(hike.id, now)

        val recipient = recipientOf(hiker)
        val notification = outcome.waitlistPosition
            ?.let { notificationFacade.prepareWaitlistNotice(recipient, hike.title, it, now) }
            ?: notificationFacade.prepareSignUpConfirmation(recipient, hike.title, now)
        deliver(notification, emailService, notificationFacade, now)
        outcome.registration.id
    }
}
