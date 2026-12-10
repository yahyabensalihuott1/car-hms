package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.dtos.queries.HikeCreateDto
import seg3x02.carhms.application.usecases.CreateHike
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hike.valueobjects.TrailSnapshot
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.trail.facade.TrailFacade
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class CreateHikeImpl(
    private val hikerFacade: HikerFacade,
    private val trailFacade: TrailFacade,
    private val hikeFacade: HikeFacade,
    private val clock: Clock
) : CreateHike {

    override fun createHike(hike: HikeCreateDto): UUID? = attempt {
        val now = LocalDateTime.now(clock)
        val date = hike.startDateTime.toLocalDate()
        val trail = trailFacade.getTrail(hike.trailId) ?: refuse("Sentier inconnu")
        if (!trailFacade.isOpenForHiking(trail.id, date)) refuse("Randonnée non permise sur ce sentier à cette date")
        if (!hikerFacade.canOrganize(hike.organizerId, trail.difficulty, date)) {
            refuse("Certification absente, expirée ou de niveau insuffisant")
        }
        val snapshot = TrailSnapshot(
            trail.id, trail.name, trail.difficulty, trail.startingPoint.name,
            trail.startingPoint.latitude, trail.startingPoint.longitude
        )
        hikeFacade.createHike(
            organizerId = hike.organizerId,
            trail = snapshot,
            title = hike.title,
            description = hike.description,
            start = hike.startDateTime,
            expectedDurationMinutes = hike.expectedDurationMinutes,
            registrationDeadline = hike.registrationDeadline,
            capacity = hike.capacity,
            now = now
        )
    }
}
