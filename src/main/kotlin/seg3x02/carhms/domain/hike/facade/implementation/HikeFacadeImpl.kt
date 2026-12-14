package seg3x02.carhms.domain.hike.facade.implementation

import seg3x02.carhms.domain.common.events.DomainEventEmitter
import seg3x02.carhms.domain.common.valueobjects.Actor
import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hike.events.HikeBecameFull
import seg3x02.carhms.domain.hike.events.HikeCancelled
import seg3x02.carhms.domain.hike.events.HikeClosed
import seg3x02.carhms.domain.hike.events.HikeCreated
import seg3x02.carhms.domain.hike.events.HikeReminderSent
import seg3x02.carhms.domain.hike.events.HikeReopened
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hike.factories.HikeFactory
import seg3x02.carhms.domain.hike.repositories.HikeRepository
import seg3x02.carhms.domain.hike.services.HikeSearchService
import seg3x02.carhms.domain.hike.valueobjects.Capacity
import seg3x02.carhms.domain.hike.valueobjects.HikeSchedule
import seg3x02.carhms.domain.hike.valueobjects.HikeSearchCriteria
import seg3x02.carhms.domain.hike.valueobjects.TrailSnapshot
import java.time.LocalDateTime
import java.util.UUID

class HikeFacadeImpl(
    private val hikeFactory: HikeFactory,
    private val hikeRepository: HikeRepository,
    private val eventEmitter: DomainEventEmitter,
    private val searchService: HikeSearchService = HikeSearchService()
) : HikeFacade {

    override fun createHike(
        organizerId: UUID,
        trail: TrailSnapshot,
        title: String,
        description: String,
        start: LocalDateTime,
        expectedDurationMinutes: Int,
        registrationDeadline: LocalDateTime,
        capacity: Int,
        meetingPoint: GeoPoint?,
        now: LocalDateTime
    ): UUID {
        val schedule = HikeSchedule(start, expectedDurationMinutes, registrationDeadline)
        if (!start.isAfter(now)) throw BusinessRuleException("La randonnée doit être dans le futur")
        if (!registrationDeadline.isAfter(now)) throw BusinessRuleException("La date limite doit être après la création (H11)")
        val hike = hikeFactory.createHike(organizerId, trail, title, description, schedule, Capacity(capacity), meetingPoint, now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeCreated(hike.id, organizerId, trail.trailId, now))
        return hike.id
    }

    override fun getHike(hikeId: UUID): Hike? = hikeRepository.find(hikeId)

    override fun allHikes(): List<Hike> = hikeRepository.findAll().sortedBy { it.schedule.start }

    override fun searchHikes(criteria: HikeSearchCriteria): List<Hike> =
        searchService.select(hikeRepository.findAll(), criteria)

    override fun markFull(hikeId: UUID, now: LocalDateTime) {
        val hike = load(hikeId)
        hike.markFull(now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeBecameFull(hikeId, now))
    }

    override fun reopen(hikeId: UUID, now: LocalDateTime) {
        val hike = load(hikeId)
        hike.reopen(now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeReopened(hikeId, now))
    }

    override fun closeHike(hikeId: UUID, now: LocalDateTime) {
        val hike = load(hikeId)
        hike.close(now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeClosed(hikeId, now))
    }

    override fun cancelHike(hikeId: UUID, by: Actor, reason: String, now: LocalDateTime) {
        val hike = load(hikeId)
        hike.cancel(by, reason, now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeCancelled(hikeId, by.userId, reason, now))
    }

    override fun markReminderSent(hikeId: UUID, now: LocalDateTime) {
        val hike = load(hikeId)
        hike.markReminderSent(now)
        hikeRepository.save(hike)
        eventEmitter.emit(HikeReminderSent(hikeId, now))
    }

    private fun load(hikeId: UUID): Hike =
        hikeRepository.find(hikeId) ?: throw BusinessRuleException("Randonnée inconnue")
}
