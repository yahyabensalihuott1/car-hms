package seg3x02.carhms.domain.registration.events

import seg3x02.carhms.domain.common.events.DomainEvent
import java.time.LocalDateTime
import java.util.UUID

data class HikerSignedUp(
    val registrationId: UUID,
    val hikerId: UUID,
    val hikeId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class HikerWaitlisted(
    val registrationId: UUID,
    val hikerId: UUID,
    val hikeId: UUID,
    val position: Int,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class RegistrationCancelled(
    val registrationId: UUID,
    val hikerId: UUID,
    val hikeId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class WaitlistedHikerPromoted(
    val registrationId: UUID,
    val hikerId: UUID,
    val hikeId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent
