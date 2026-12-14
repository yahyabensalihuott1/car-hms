package seg3x02.carhms.domain.hike.valueobjects

import seg3x02.carhms.domain.common.valueobjects.Actor
import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import java.time.LocalDateTime
import java.util.UUID

/** Statuts persistés ; « terminée » est calculé à partir de la date (Hike.isCompleted). */
enum class HikeStatus { OPEN, FULL, CLOSED, CANCELLED }

/** Horaire d'une randonnée et ses invariants temporels. */
data class HikeSchedule(
    val start: LocalDateTime,
    val expectedDurationMinutes: Int,
    val registrationDeadline: LocalDateTime
) {
    init {
        require(expectedDurationMinutes > 0) { "La durée doit être positive" }
        require(!registrationDeadline.isAfter(start)) { "La date limite doit précéder le début" }
        require(!registrationDeadline.isBefore(start.minusDays(MAX_DEADLINE_DAYS))) {
            "La date limite doit être au plus $MAX_DEADLINE_DAYS jours avant le début"
        }
    }

    val end: LocalDateTime get() = start.plusMinutes(expectedDurationMinutes.toLong())

    companion object {
        const val MAX_DEADLINE_DAYS = 14L
    }
}

data class Capacity(val value: Int) {
    init {
        require(value > 0) { "La capacité doit être positive" }
    }
}

/** Copie des informations du sentier utiles à la randonnée (référence par id + données figées). */
data class TrailSnapshot(
    val trailId: UUID,
    val name: String,
    val difficulty: TrailDifficulty,
    val startingPoint: String,
    val latitude: Double,
    val longitude: Double
) {
    val start: GeoPoint get() = GeoPoint(latitude, longitude)
}

/** Élément de l'historique du cycle de vie d'une randonnée. */
data class StatusTransition(
    val from: HikeStatus?,
    val to: HikeStatus,
    val actor: Actor,
    val at: LocalDateTime,
    val reason: String? = null
)
