package seg3x02.carhms.domain.trail.entities

import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.trail.valueobjects.Season
import seg3x02.carhms.domain.trail.valueobjects.StartingPoint
import java.time.LocalDate
import java.util.UUID

/**
 * Racine de l'agrégat Sentier : copie locale, traduite dans le langage du club,
 * d'un sentier du jeu de données de la CCN.
 */
class Trail(
    val id: UUID,
    val nccId: String,
    name: String,
    difficulty: TrailDifficulty,
    season: Season,
    startingPoint: StartingPoint,
    sector: String,
    hikingAllowed: Boolean,
    route: List<List<GeoPoint>> = emptyList()
) {
    var name = name; private set
    var difficulty = difficulty; private set
    var season = season; private set
    var startingPoint = startingPoint; private set
    var sector = sector; private set
    var hikingAllowed = hikingAllowed; private set

    /** Tracé du sentier : une liste de segments, chacun étant une suite de points. */
    var route = route; private set

    fun isOpenForHikingOn(date: LocalDate): Boolean = hikingAllowed && season.contains(date)

    /** Met à jour la copie locale à partir d'une nouvelle version des données de la CCN. */
    fun refresh(
        name: String,
        difficulty: TrailDifficulty,
        season: Season,
        startingPoint: StartingPoint,
        sector: String,
        hikingAllowed: Boolean,
        route: List<List<GeoPoint>>
    ) {
        this.name = name
        this.difficulty = difficulty
        this.season = season
        this.startingPoint = startingPoint
        this.sector = sector
        this.hikingAllowed = hikingAllowed
        this.route = route
    }
}
