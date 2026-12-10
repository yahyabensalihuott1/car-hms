package seg3x02.carhms.domain.hike.valueobjects

import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import java.time.LocalDate

/** Critères de recherche (spécification) ; un critère nul est ignoré. */
data class HikeSearchCriteria(
    val trailName: String? = null,
    val date: LocalDate? = null,
    val difficulty: TrailDifficulty? = null,
    val maxDifficulty: TrailDifficulty? = null
)
