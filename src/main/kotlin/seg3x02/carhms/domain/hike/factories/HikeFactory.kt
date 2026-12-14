package seg3x02.carhms.domain.hike.factories

import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hike.valueobjects.Capacity
import seg3x02.carhms.domain.hike.valueobjects.HikeSchedule
import seg3x02.carhms.domain.hike.valueobjects.TrailSnapshot
import java.time.LocalDateTime
import java.util.UUID

interface HikeFactory {
    /** Crée une randonnée OUVERTE avec un nouvel identifiant et consigne sa création par l'organisateur. */
    fun createHike(
        organizerId: UUID,
        trail: TrailSnapshot,
        title: String,
        description: String,
        schedule: HikeSchedule,
        capacity: Capacity,
        meetingPoint: GeoPoint?,
        now: LocalDateTime
    ): Hike
}
