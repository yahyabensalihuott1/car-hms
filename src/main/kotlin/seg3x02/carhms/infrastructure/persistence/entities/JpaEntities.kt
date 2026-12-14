package seg3x02.carhms.infrastructure.persistence.entities

import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Embeddable
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table
import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hike.valueobjects.HikeStatus
import seg3x02.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3x02.carhms.domain.identity.valueobjects.Role
import seg3x02.carhms.domain.notification.valueobjects.NotificationType
import seg3x02.carhms.domain.registration.valueobjects.RegistrationStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/*
 * Modèle de persistance (tables). Il est distinct du modèle du domaine : les adaptateurs
 * de dépôts (paquetage persistence.adapters) font la traduction dans les deux sens, ce qui
 * garde le domaine indépendant de JPA.
 */

@Entity
@Table(name = "hikers")
class HikerEntity(
    @Id var id: UUID,
    @Column(nullable = false, unique = true) var email: String,
    var firstName: String,
    var lastName: String,
    var phone: String,
    var street: String,
    var city: String,
    var province: String,
    var postalCode: String,
    var dateOfBirth: LocalDate,
    var emergencyContactName: String,
    var emergencyContactPhone: String,
    @Enumerated(EnumType.STRING) var skillLevel: SkillLevel,
    @Enumerated(EnumType.STRING) var membershipStatus: MembershipStatus,
    var waiverAcceptedAt: LocalDateTime,
    var guardianName: String?,
    @Column(unique = true) var certificateNumber: String?,
    var certificationIssueDate: LocalDate?,
    var certificationExpiryDate: LocalDate?,
    @Enumerated(EnumType.STRING) var organizerLevel: TrailDifficulty?
)

@Entity
@Table(name = "invitation_codes")
class InvitationCodeEntity(
    @Id var code: String,
    var usedBy: UUID?,
    var usedAt: LocalDateTime?
)

@Entity
@Table(name = "trails")
class TrailEntity(
    @Id var id: UUID,
    @Column(nullable = false, unique = true) var nccId: String,
    var name: String,
    @Enumerated(EnumType.STRING) var difficulty: TrailDifficulty,
    var seasonFirstMonth: Int,
    var seasonLastMonth: Int,
    var startingPointName: String,
    var startLatitude: Double,
    var startLongitude: Double,
    var sector: String,
    var hikingAllowed: Boolean,
    /** Tracé en JSON : [[[lat, lon], …], …] (un tableau par segment). */
    @Column(length = 2_000_000) var routeJson: String
)

@Embeddable
class StatusTransitionEmbeddable(
    @Enumerated(EnumType.STRING) var fromStatus: HikeStatus?,
    @Enumerated(EnumType.STRING) var toStatus: HikeStatus,
    var actorId: UUID?,
    var transitionAt: LocalDateTime,
    @Column(length = 1000) var reason: String?
)

@Entity
@Table(name = "hikes")
class HikeEntity(
    @Id var id: UUID,
    var organizerId: UUID,
    var trailId: UUID,
    var trailName: String,
    @Enumerated(EnumType.STRING) var trailDifficulty: TrailDifficulty,
    var trailStartingPoint: String,
    var trailLatitude: Double,
    var trailLongitude: Double,
    var title: String,
    @Column(length = 4000) var description: String,
    var startDateTime: LocalDateTime,
    var expectedDurationMinutes: Int,
    var registrationDeadline: LocalDateTime,
    var capacity: Int,
    @Enumerated(EnumType.STRING) var status: HikeStatus,
    var reminderSentAt: LocalDateTime?,
    var meetingLatitude: Double?,
    var meetingLongitude: Double?,
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "hike_transitions", joinColumns = [JoinColumn(name = "hike_id")])
    @OrderColumn(name = "position")
    var history: MutableList<StatusTransitionEmbeddable> = mutableListOf()
)

@Entity
@Table(
    name = "registrations",
    indexes = [Index(columnList = "hikeId"), Index(columnList = "hikerId")]
)
class RegistrationEntity(
    @Id var id: UUID,
    var hikerId: UUID,
    var hikeId: UUID,
    var registeredAt: LocalDateTime,
    @Enumerated(EnumType.STRING) var status: RegistrationStatus,
    var cancelledAt: LocalDateTime?
)

@Entity
@Table(name = "notifications", indexes = [Index(columnList = "sentAt")])
class NotificationEntity(
    @Id var id: UUID,
    var recipientId: UUID,
    var recipientEmail: String,
    var recipientName: String,
    @Enumerated(EnumType.STRING) var type: NotificationType,
    var subject: String,
    @Column(length = 4000) var body: String,
    var weatherWarning: Boolean,
    var createdAt: LocalDateTime,
    var sentAt: LocalDateTime?
)

@Entity
@Table(name = "user_accounts")
class UserAccountEntity(
    @Id var id: UUID,
    @Column(nullable = false, unique = true) var email: String,
    var passwordHash: String,
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_account_roles", joinColumns = [JoinColumn(name = "account_id")])
    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    var roles: MutableSet<Role> = mutableSetOf()
)
