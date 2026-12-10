package seg3x02.carhms.domain.trail.facade.implementation

import seg3x02.carhms.domain.trail.entities.Trail
import seg3x02.carhms.domain.trail.facade.TrailFacade
import seg3x02.carhms.domain.trail.repositories.TrailRepository
import java.time.LocalDate
import java.util.UUID

class TrailFacadeImpl(private val trailRepository: TrailRepository) : TrailFacade {
    override fun getTrail(trailId: UUID): Trail? = trailRepository.find(trailId)

    override fun isOpenForHiking(trailId: UUID, date: LocalDate): Boolean =
        trailRepository.find(trailId)?.isOpenForHikingOn(date) ?: false
}
