package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.usecases.CloseHike
import seg3x02.carhms.domain.hike.facade.HikeFacade
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class CloseHikeImpl(
    private val hikeFacade: HikeFacade,
    private val clock: Clock
) : CloseHike {

    override fun closeHike(hikeId: UUID): Boolean = attempt {
        hikeFacade.closeHike(hikeId, LocalDateTime.now(clock))
        true
    } ?: false
}
