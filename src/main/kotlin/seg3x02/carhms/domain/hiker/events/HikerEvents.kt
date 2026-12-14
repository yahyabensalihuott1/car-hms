package seg3x02.carhms.domain.hiker.events

import seg3x02.carhms.domain.common.events.DomainEvent
import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hiker.valueobjects.MembershipStatus
import java.time.LocalDateTime
import java.util.UUID

data class HikerRegistered(
    val hikerId: UUID,
    val email: String,
    val guardianName: String?,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class InvitationCodeIssued(
    val code: String,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class InvitationCodeUsed(
    val code: String,
    val hikerId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class HikerProfileUpdated(
    val hikerId: UUID,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class MembershipStatusChanged(
    val hikerId: UUID,
    val from: MembershipStatus,
    val to: MembershipStatus,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class SkillLevelChanged(
    val hikerId: UUID,
    val from: SkillLevel,
    val to: SkillLevel,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent

data class LeaderCertificationRecorded(
    val hikerId: UUID,
    val certificateNumber: String,
    val organizerLevel: TrailDifficulty,
    override val occurredOn: LocalDateTime,
    override val eventId: UUID = UUID.randomUUID()
) : DomainEvent
