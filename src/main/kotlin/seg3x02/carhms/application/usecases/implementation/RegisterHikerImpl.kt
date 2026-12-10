package seg3x02.carhms.application.usecases.implementation

import java.time.Clock
import java.util.UUID
import seg3x02.carhms.application.dtos.queries.HikerRegistrationDto
import seg3x02.carhms.application.services.PasswordHasher
import seg3x02.carhms.application.usecases.RegisterHiker
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.identity.facade.IdentityFacade

class RegisterHikerImpl(
    private val hikerFacade: HikerFacade,
    private val identityFacade: IdentityFacade,
    private val passwordHasher: PasswordHasher,
    private val clock: Clock
) : RegisterHiker {
    override fun registerHiker(registration: HikerRegistrationDto): UUID? {
        TODO("Cas d'utilisation non implémenté")
    }
}
