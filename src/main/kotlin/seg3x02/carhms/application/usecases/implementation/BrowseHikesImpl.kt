package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.dtos.queries.HikeSearchDto
import seg3x02.carhms.application.dtos.responses.HikeDetailsDto
import seg3x02.carhms.application.dtos.responses.HikeSummaryDto
import seg3x02.carhms.application.dtos.responses.StatusTransitionDto
import seg3x02.carhms.application.usecases.BrowseHikes
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hike.valueobjects.HikeSearchCriteria
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.identity.facade.IdentityFacade
import seg3x02.carhms.domain.identity.valueobjects.Role
import seg3x02.carhms.domain.registration.facade.RegistrationFacade
import seg3x02.carhms.domain.trail.facade.TrailFacade
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class BrowseHikesImpl(
    private val hikeFacade: HikeFacade,
    private val hikerFacade: HikerFacade,
    private val registrationFacade: RegistrationFacade,
    private val trailFacade: TrailFacade,
    private val identityFacade: IdentityFacade,
    private val clock: Clock
) : BrowseHikes {

    override fun listOpenHikes(): List<HikeSummaryDto> =
        hikeFacade.searchHikes(HikeSearchCriteria()).map(::toSummary)

    override fun searchHikes(criteria: HikeSearchDto): List<HikeSummaryDto> {
        val difficulty = criteria.difficulty?.takeIf { it.isNotBlank() }?.let { name ->
            TrailDifficulty.entries.firstOrNull { it.name == name } ?: return emptyList()
        }
        val trailName = criteria.trailName?.takeIf { it.isNotBlank() }
        return hikeFacade.searchHikes(HikeSearchCriteria(trailName, criteria.date, difficulty)).map(::toSummary)
    }

    override fun listHikesForHiker(hikerId: UUID): List<HikeSummaryDto> {
        val hiker = hikerFacade.getHiker(hikerId) ?: return emptyList()
        val hardest = TrailDifficulty.entries.filter { hiker.skillLevel.canAttempt(it) }.maxByOrNull { it.rank }
            ?: return emptyList()
        return hikeFacade.searchHikes(HikeSearchCriteria(maxDifficulty = hardest)).map(::toSummary)
    }

    override fun getHikeDetails(hikeId: UUID, viewerId: UUID?): HikeDetailsDto? {
        val hike = hikeFacade.getHike(hikeId) ?: return null
        if (viewerId == null && !hike.isListed()) return null
        val now = LocalDateTime.now(clock)
        val registrations = registrationFacade.confirmedRegistrations(hike.id)
        val waitlist = registrationFacade.countWaitlisted(hike.id)
        val canSeeHistory = viewerId != null &&
            (hike.isOrganizedBy(viewerId) || identityFacade.hasRole(viewerId, Role.ADMINISTRATOR))
        val route = trailFacade.getTrail(hike.trail.trailId)?.route.orEmpty()
        return HikeDetailsDto(
            hikeId = hike.id,
            title = hike.title,
            description = hike.description,
            trailId = hike.trail.trailId,
            trailName = hike.trail.name,
            difficulty = hike.trail.difficulty.name,
            startDateTime = hike.schedule.start,
            expectedDurationMinutes = hike.schedule.expectedDurationMinutes,
            registrationDeadline = hike.schedule.registrationDeadline,
            capacity = hike.capacity.value,
            confirmedCount = registrations.size,
            waitlistCount = waitlist,
            remainingSpots = (hike.capacity.value - registrations.size).coerceAtLeast(0),
            status = hike.status.name,
            completed = hike.isCompleted(now),
            acceptsRegistrations = hike.acceptsRegistrationChanges(now),
            organizerId = hike.organizerId,
            organizerName = organizerName(hike),
            startingPoint = hike.trail.startingPoint,
            trailStart = hike.trail.start.toDto(),
            meetingPoint = hike.effectiveMeetingPoint.toDto(),
            meetingPointChosen = hike.meetingPoint != null,
            route = route.map { segment -> segment.map { it.toDto() } },
            reminderSent = hike.reminderSentAt != null,
            history = if (!canSeeHistory) emptyList() else hike.history.map { t ->
                StatusTransitionDto(
                    from = t.from?.name,
                    to = t.to.name,
                    actorName = t.actor.userId?.let { id -> hikerFacade.getHiker(id)?.name?.fullName ?: "Administrateur" } ?: "Système",
                    at = t.at,
                    reason = t.reason
                )
            }
        )
    }

    override fun listHikesOrganizedBy(organizerId: UUID): List<HikeSummaryDto> =
        hikeFacade.allHikes().filter { it.isOrganizedBy(organizerId) }.map(::toSummary)

    private fun organizerName(hike: Hike) = hikerFacade.getHiker(hike.organizerId)?.name?.fullName ?: ""

    private fun toSummary(hike: Hike): HikeSummaryDto =
        summaryOf(hike, organizerName(hike), registrationFacade.countConfirmed(hike.id))
}
