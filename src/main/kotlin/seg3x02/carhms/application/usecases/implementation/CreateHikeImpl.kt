package seg3x02.carhms.application.usecases.implementation

import java.time.Clock
import java.util.UUID
import seg3x02.carhms.application.dtos.queries.HikeCreateDto
import seg3x02.carhms.application.usecases.CreateHike
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.trail.facade.TrailFacade

class CreateHikeImpl(
    private val hikerFacade: HikerFacade,
    private val trailFacade: TrailFacade,
    private val hikeFacade: HikeFacade,
    private val clock: Clock
) : CreateHike {
    override fun createHike(hike: HikeCreateDto): UUID? {
        TODO("Cas d'utilisation non implémenté")
    }
}
