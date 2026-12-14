package seg3x02.carhms.domain.trail.factories

import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.trail.entities.Trail
import seg3x02.carhms.domain.trail.valueobjects.Season
import seg3x02.carhms.domain.trail.valueobjects.StartingPoint

interface TrailFactory {
    fun createTrail(
        nccId: String,
        name: String,
        difficulty: TrailDifficulty,
        season: Season,
        startingPoint: StartingPoint,
        sector: String,
        hikingAllowed: Boolean,
        route: List<List<GeoPoint>> = emptyList()
    ): Trail
}
