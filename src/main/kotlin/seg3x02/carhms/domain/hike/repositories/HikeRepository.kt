package seg3x02.carhms.domain.hike.repositories

import seg3x02.carhms.domain.hike.entities.Hike
import java.util.UUID

interface HikeRepository {
    fun find(id: UUID): Hike?
    fun findAll(): List<Hike>
    fun save(hike: Hike): Hike
}
