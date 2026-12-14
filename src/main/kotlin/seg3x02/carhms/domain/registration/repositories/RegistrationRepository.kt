package seg3x02.carhms.domain.registration.repositories

import seg3x02.carhms.domain.registration.entities.Registration
import java.util.UUID

interface RegistrationRepository {
    fun find(id: UUID): Registration?
    fun findByHike(hikeId: UUID): List<Registration>
    fun findByHiker(hikerId: UUID): List<Registration>
    fun save(registration: Registration): Registration
}
