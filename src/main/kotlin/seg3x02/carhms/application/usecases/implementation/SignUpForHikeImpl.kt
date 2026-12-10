package seg3x02.carhms.application.usecases.implementation

import java.time.Clock
import java.util.UUID
import seg3x02.carhms.application.dtos.queries.SignUpDto
import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.usecases.SignUpForHike
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.registration.facade.RegistrationFacade

class SignUpForHikeImpl(
    private val hikerFacade: HikerFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val notificationFacade: NotificationFacade,
    private val emailService: EmailService,
    private val clock: Clock
) : SignUpForHike {
    override fun signUpForHike(signUp: SignUpDto): UUID? {
        TODO("Cas d'utilisation non implémenté")
    }
}
