package seg3x02.carhms.domain.trail.facade

import seg3x02.carhms.domain.trail.entities.Trail
import java.time.LocalDate
import java.util.UUID

/** Opérations du catalogue des sentiers offertes à la couche application (lecture seule). */
interface TrailFacade {
    fun getTrail(trailId: UUID): Trail?
    fun isOpenForHiking(trailId: UUID, date: LocalDate): Boolean
}
