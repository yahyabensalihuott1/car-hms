package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.dtos.queries.HikeSearchDto
import seg3x02.carhms.application.dtos.responses.HikeSummaryDto
import seg3x02.carhms.application.usecases.BrowseHikes
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hike.valueobjects.HikeSearchCriteria
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.registration.facade.RegistrationFacade
import java.util.UUID

class BrowseHikesImpl(
    private val hikeFacade: HikeFacade,
    private val hikerFacade: HikerFacade,
    private val registrationFacade: RegistrationFacade
) : BrowseHikes {

    override fun listOpenHikes(): List<HikeSummaryDto> =
        hikeFacade.searchHikes(HikeSearchCriteria()).map(::toSummary)

    override fun searchHikes(criteria: HikeSearchDto): List<HikeSummaryDto> {
        val difficulty = criteria.difficulty?.let { name ->
            TrailDifficulty.entries.firstOrNull { it.name == name } ?: return emptyList()
        }
        return hikeFacade.searchHikes(HikeSearchCriteria(criteria.trailName, criteria.date, difficulty)).map(::toSummary)
    }

    override fun listHikesForHiker(hikerId: UUID): List<HikeSummaryDto> {
        val hiker = hikerFacade.getHiker(hikerId) ?: return emptyList()
        val hardest = TrailDifficulty.entries.filter { hiker.skillLevel.canAttempt(it) }.maxByOrNull { it.rank }
            ?: return emptyList()
        return hikeFacade.searchHikes(HikeSearchCriteria(maxDifficulty = hardest)).map(::toSummary)
    }

    private fun toSummary(hike: Hike): HikeSummaryDto {
        val organizer = hikerFacade.getHiker(hike.organizerId)
        val confirmed = registrationFacade.countConfirmed(hike.id)
        return HikeSummaryDto(
            hikeId = hike.id,
            title = hike.title,
            trailName = hike.trail.name,
            difficulty = hike.trail.difficulty.name,
            startDateTime = hike.schedule.start,
            startingPoint = hike.trail.startingPoint,
            organizerName = organizer?.name?.fullName ?: "",
            status = hike.status.name,
            remainingSpots = (hike.capacity.value - confirmed).coerceAtLeast(0)
        )
    }
}
