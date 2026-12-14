package seg3x02.carhms.domain.trail.facade.implementation

import seg3x02.carhms.domain.common.events.DomainEventEmitter
import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.trail.entities.Trail
import seg3x02.carhms.domain.trail.events.TrailImported
import seg3x02.carhms.domain.trail.events.TrailRefreshed
import seg3x02.carhms.domain.trail.facade.TrailFacade
import seg3x02.carhms.domain.trail.factories.TrailFactory
import seg3x02.carhms.domain.trail.repositories.TrailRepository
import seg3x02.carhms.domain.trail.valueobjects.Season
import seg3x02.carhms.domain.trail.valueobjects.StartingPoint
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class TrailFacadeImpl(
    private val trailFactory: TrailFactory,
    private val trailRepository: TrailRepository,
    private val eventEmitter: DomainEventEmitter
) : TrailFacade {

    override fun getTrail(trailId: UUID): Trail? = trailRepository.find(trailId)

    override fun allTrails(): List<Trail> = trailRepository.findAll().sortedBy { it.name }

    override fun isOpenForHiking(trailId: UUID, date: LocalDate): Boolean =
        trailRepository.find(trailId)?.isOpenForHikingOn(date) ?: false

    override fun importTrail(
        nccId: String,
        name: String,
        difficulty: TrailDifficulty,
        season: Season,
        startingPoint: StartingPoint,
        sector: String,
        hikingAllowed: Boolean,
        route: List<List<GeoPoint>>,
        now: LocalDateTime
    ): UUID {
        val existing = trailRepository.findByNccId(nccId)
        return if (existing == null) {
            val trail = trailFactory.createTrail(nccId, name, difficulty, season, startingPoint, sector, hikingAllowed, route)
            trailRepository.save(trail)
            eventEmitter.emit(TrailImported(trail.id, nccId, now))
            trail.id
        } else {
            existing.refresh(name, difficulty, season, startingPoint, sector, hikingAllowed, route)
            trailRepository.save(existing)
            eventEmitter.emit(TrailRefreshed(existing.id, nccId, now))
            existing.id
        }
    }
}
