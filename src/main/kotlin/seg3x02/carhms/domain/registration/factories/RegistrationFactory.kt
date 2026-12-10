package seg3x02.carhms.domain.registration.factories

import seg3x02.carhms.domain.registration.entities.Registration
import seg3x02.carhms.domain.registration.valueobjects.RegistrationStatus
import java.time.LocalDateTime
import java.util.UUID

interface RegistrationFactory {
    /** Crée une inscription avec un nouvel identifiant ; registeredAt = now. */
    fun createRegistration(hikerId: UUID, hikeId: UUID, status: RegistrationStatus, now: LocalDateTime): Registration
}
