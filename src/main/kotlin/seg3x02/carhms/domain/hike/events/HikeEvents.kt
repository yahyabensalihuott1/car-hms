package seg3x02.carhms.domain.hike.events

import seg3x02.carhms.domain.common.events.DomainEvent
import java.time.LocalDateTime
import java.util.UUID

data class HikeCreated(
    val hikeId: UUID,
    val organizerId: UUID,
    val trailId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class HikeBecameFull(
    val hikeId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class HikeReopened(
    val hikeId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class HikeClosed(
    val hikeId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class HikeCancelled(
    val hikeId: UUID,
    val cancelledBy: UUID?,
    val reason: String,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class HikeReminderSent(
    val hikeId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent
