package seg3x02.carhms.domain.hike.facade

import seg3x02.carhms.domain.common.valueobjects.Actor
import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hike.valueobjects.HikeSearchCriteria
import seg3x02.carhms.domain.hike.valueobjects.TrailSnapshot
import java.time.LocalDateTime
import java.util.UUID

/** Opérations du sous-domaine Randonnées offertes à la couche application. */
interface HikeFacade {
    fun createHike(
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
    ): UUID

    fun getHike(hikeId: UUID): Hike?
    fun allHikes(): List<Hike>
    fun searchHikes(criteria: HikeSearchCriteria): List<Hike>
    fun markFull(hikeId: UUID, now: LocalDateTime)
    fun reopen(hikeId: UUID, now: LocalDateTime)
    fun closeHike(hikeId: UUID, now: LocalDateTime)
    fun cancelHike(hikeId: UUID, by: Actor, reason: String, now: LocalDateTime)
    fun markReminderSent(hikeId: UUID, now: LocalDateTime)
}
