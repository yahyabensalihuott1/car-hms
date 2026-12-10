package seg3x02.carhms.application.usecases.implementation

import java.time.Clock
import seg3x02.carhms.application.dtos.queries.HikeCancelDto
import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.usecases.CancelHike
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.identity.facade.IdentityFacade
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.registration.facade.RegistrationFacade

class CancelHikeImpl(
    private val hikerFacade: HikerFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val identityFacade: IdentityFacade,
    private val notificationFacade: NotificationFacade,
    private val emailService: EmailService,
    private val clock: Clock
) : CancelHike {
    override fun cancelHike(cancellation: HikeCancelDto): Boolean {
        TODO("Cas d'utilisation non implémenté")
    }
}
