package seg3x02.carhms.domain.identity.events

import seg3x02.carhms.domain.common.events.DomainEvent
import seg3x02.carhms.domain.identity.valueobjects.Role
import java.time.LocalDateTime
import java.util.UUID

data class UserAccountCreated(
    val userId: UUID,
    val email: String,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class RoleGranted(
    val userId: UUID,
    val role: Role,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class PasswordChanged(
    val userId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent
