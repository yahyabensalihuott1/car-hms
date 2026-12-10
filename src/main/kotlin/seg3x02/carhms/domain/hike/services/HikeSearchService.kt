package seg3x02.carhms.domain.hike.services

import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hike.valueobjects.HikeSearchCriteria

/** Service de domaine : sélectionne les randonnées listées (ouvertes ou complètes) selon des critères. */
class HikeSearchService {
    fun select(hikes: List<Hike>, criteria: HikeSearchCriteria): List<Hike> =
        hikes.filter { it.isListed() }
            .filter { criteria.trailName == null || it.trail.name.equals(criteria.trailName, ignoreCase = true) }
            .filter { criteria.date == null || it.schedule.start.toLocalDate() == criteria.date }
            .filter { criteria.difficulty == null || it.trail.difficulty == criteria.difficulty }
            .filter { criteria.maxDifficulty == null || it.trail.difficulty.isAtMost(criteria.maxDifficulty) }
            .sortedBy { it.schedule.start }
}
