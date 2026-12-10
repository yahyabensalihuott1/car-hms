package seg3x02.carhms.application.usecases.implementation

import java.util.UUID
import seg3x02.carhms.application.dtos.queries.HikeSearchDto
import seg3x02.carhms.application.dtos.responses.HikeSummaryDto
import seg3x02.carhms.application.usecases.BrowseHikes
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.registration.facade.RegistrationFacade

class BrowseHikesImpl(
    private val hikeFacade: HikeFacade,
    private val hikerFacade: HikerFacade,
    private val registrationFacade: RegistrationFacade
) : BrowseHikes {
    override fun listOpenHikes(): List<HikeSummaryDto> {
        TODO("Cas d'utilisation non implémenté")
    }

    override fun searchHikes(criteria: HikeSearchDto): List<HikeSummaryDto> {
        TODO("Cas d'utilisation non implémenté")
    }

    override fun listHikesForHiker(hikerId: UUID): List<HikeSummaryDto> {
        TODO("Cas d'utilisation non implémenté")
    }
}
