package seg3x02.carhms.application.usecases.implementation

import java.time.Clock
import java.util.UUID
import seg3x02.carhms.application.usecases.CloseHike
import seg3x02.carhms.domain.hike.facade.HikeFacade

class CloseHikeImpl(
    private val hikeFacade: HikeFacade,
    private val clock: Clock
) : CloseHike {
    override fun closeHike(hikeId: UUID): Boolean {
        TODO("Cas d'utilisation non implémenté")
    }
}
