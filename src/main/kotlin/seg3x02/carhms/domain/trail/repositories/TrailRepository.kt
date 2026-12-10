package seg3x02.carhms.domain.trail.repositories

import seg3x02.carhms.domain.trail.entities.Trail
import java.util.UUID

interface TrailRepository {
    fun find(id: UUID): Trail?
    fun findByName(name: String): Trail?
    fun save(trail: Trail): Trail
}
