package seg3x02.carhms.application.usecases.implementation

import java.time.Clock
import seg3x02.carhms.application.dtos.queries.HikerAdminUpdateDto
import seg3x02.carhms.application.dtos.queries.HikerProfileUpdateDto
import seg3x02.carhms.application.dtos.queries.LeaderCertificationCreateDto
import seg3x02.carhms.application.services.PasswordHasher
import seg3x02.carhms.application.usecases.UpdateHiker
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.identity.facade.IdentityFacade

class UpdateHikerImpl(
    private val hikerFacade: HikerFacade,
    private val identityFacade: IdentityFacade,
    private val passwordHasher: PasswordHasher,
    private val clock: Clock
) : UpdateHiker {
    override fun updateHikerProfile(update: HikerProfileUpdateDto): Boolean {
        TODO("Cas d'utilisation non implémenté")
    }

    override fun updateHikerAdministrativeInfo(update: HikerAdminUpdateDto): Boolean {
        TODO("Cas d'utilisation non implémenté")
    }

    override fun recordLeaderCertification(certification: LeaderCertificationCreateDto): Boolean {
        TODO("Cas d'utilisation non implémenté")
    }
}
