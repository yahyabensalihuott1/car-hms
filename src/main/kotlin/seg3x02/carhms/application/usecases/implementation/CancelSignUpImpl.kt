package seg3x02.carhms.application.usecases.implementation

import java.time.Clock
import seg3x02.carhms.application.dtos.queries.CancelSignUpDto
import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.usecases.CancelSignUp
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.registration.facade.RegistrationFacade

class CancelSignUpImpl(
    private val hikerFacade: HikerFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val notificationFacade: NotificationFacade,
    private val emailService: EmailService,
    private val clock: Clock
) : CancelSignUp {
    override fun cancelSignUp(cancellation: CancelSignUpDto): Boolean {
        TODO("Cas d'utilisation non implémenté")
    }
}
