package seg3x02.carhms.domain.trail.facade

import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.trail.entities.Trail
import seg3x02.carhms.domain.trail.valueobjects.Season
import seg3x02.carhms.domain.trail.valueobjects.StartingPoint
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/** Opérations du catalogue des sentiers offertes à la couche application. */
interface TrailFacade {
    fun getTrail(trailId: UUID): Trail?
    fun allTrails(): List<Trail>
    fun isOpenForHiking(trailId: UUID, date: LocalDate): Boolean

    /** Ajoute un sentier de la CCN au catalogue ou met à jour sa copie locale ; retourne son id. */
    fun importTrail(
        nccId: String,
        name: String,
        difficulty: TrailDifficulty,
        season: Season,
        startingPoint: StartingPoint,
        sector: String,
        hikingAllowed: Boolean,
        route: List<List<GeoPoint>>,
        now: LocalDateTime
    ): UUID
}
