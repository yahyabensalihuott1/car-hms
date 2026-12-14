package seg3x02.carhms.application.usecases

import seg3x02.carhms.application.dtos.queries.HikeSearchDto
import seg3x02.carhms.application.dtos.responses.HikeDetailsDto
import seg3x02.carhms.application.dtos.responses.HikeSummaryDto
import java.util.UUID

interface BrowseHikes {
    fun listOpenHikes(): List<HikeSummaryDto>
    fun searchHikes(criteria: HikeSearchDto): List<HikeSummaryDto>
    fun listHikesForHiker(hikerId: UUID): List<HikeSummaryDto>

    /** Détail d'une randonnée ; un visiteur (viewerId nul) ne voit que les randonnées ouvertes ou complètes. */
    fun getHikeDetails(hikeId: UUID, viewerId: UUID?): HikeDetailsDto?

    /** Toutes les randonnées d'un organisateur, quel que soit leur statut. */
    fun listHikesOrganizedBy(organizerId: UUID): List<HikeSummaryDto>
}
