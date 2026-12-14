package seg3x02.carhms.domain.trail.events

import seg3x02.carhms.domain.common.events.DomainEvent
import java.time.LocalDateTime
import java.util.UUID

/** Un sentier de la CCN a été ajouté au catalogue local. */
data class TrailImported(
    val trailId: UUID,
    val nccId: String,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

/** Un sentier du catalogue local a été mis à jour à partir des données de la CCN. */
data class TrailRefreshed(
    val trailId: UUID,
    val nccId: String,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent
