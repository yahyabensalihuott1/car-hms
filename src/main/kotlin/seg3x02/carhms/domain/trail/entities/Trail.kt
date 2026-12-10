package seg3x02.carhms.domain.trail.entities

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
    val name: String,
    val difficulty: TrailDifficulty,
    val season: Season,
    val startingPoint: StartingPoint,
    val sector: String,
    val hikingAllowed: Boolean
) {
    fun isOpenForHikingOn(date: LocalDate): Boolean = hikingAllowed && season.contains(date)
}
