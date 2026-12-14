package seg3x02.carhms.infrastructure.persistence.adapters

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.springframework.stereotype.Component
import seg3x02.carhms.domain.common.valueobjects.Actor
import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hike.repositories.HikeRepository
import seg3x02.carhms.domain.hike.valueobjects.Capacity
import seg3x02.carhms.domain.hike.valueobjects.HikeSchedule
import seg3x02.carhms.domain.hike.valueobjects.StatusTransition
import seg3x02.carhms.domain.hike.valueobjects.TrailSnapshot
import seg3x02.carhms.domain.hiker.entities.Hiker
import seg3x02.carhms.domain.hiker.entities.InvitationCode
import seg3x02.carhms.domain.hiker.entities.LeaderCertification
import seg3x02.carhms.domain.hiker.repositories.HikerRepository
import seg3x02.carhms.domain.hiker.repositories.InvitationCodeRepository
import seg3x02.carhms.domain.hiker.valueobjects.Address
import seg3x02.carhms.domain.hiker.valueobjects.Email
import seg3x02.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3x02.carhms.domain.hiker.valueobjects.PersonName
import seg3x02.carhms.domain.hiker.valueobjects.PhoneNumber
import seg3x02.carhms.domain.hiker.valueobjects.Waiver
import seg3x02.carhms.domain.identity.entities.UserAccount
import seg3x02.carhms.domain.identity.repositories.UserAccountRepository
import seg3x02.carhms.domain.identity.valueobjects.PasswordHash
import seg3x02.carhms.domain.notification.entities.Notification
import seg3x02.carhms.domain.notification.repositories.NotificationRepository
import seg3x02.carhms.domain.notification.valueobjects.MessageContent
import seg3x02.carhms.domain.notification.valueobjects.Recipient
import seg3x02.carhms.domain.registration.entities.Registration
import seg3x02.carhms.domain.registration.repositories.RegistrationRepository
import seg3x02.carhms.domain.trail.entities.Trail
import seg3x02.carhms.domain.trail.repositories.TrailRepository
import seg3x02.carhms.domain.trail.valueobjects.Season
import seg3x02.carhms.domain.trail.valueobjects.StartingPoint
import seg3x02.carhms.infrastructure.persistence.entities.HikeEntity
import seg3x02.carhms.infrastructure.persistence.entities.HikerEntity
import seg3x02.carhms.infrastructure.persistence.entities.InvitationCodeEntity
import seg3x02.carhms.infrastructure.persistence.entities.NotificationEntity
import seg3x02.carhms.infrastructure.persistence.entities.RegistrationEntity
import seg3x02.carhms.infrastructure.persistence.entities.StatusTransitionEmbeddable
import seg3x02.carhms.infrastructure.persistence.entities.TrailEntity
import seg3x02.carhms.infrastructure.persistence.entities.UserAccountEntity
import seg3x02.carhms.infrastructure.persistence.springdata.HikeJpaRepository
import seg3x02.carhms.infrastructure.persistence.springdata.HikerJpaRepository
import seg3x02.carhms.infrastructure.persistence.springdata.InvitationCodeJpaRepository
import seg3x02.carhms.infrastructure.persistence.springdata.NotificationJpaRepository
import seg3x02.carhms.infrastructure.persistence.springdata.RegistrationJpaRepository
import seg3x02.carhms.infrastructure.persistence.springdata.TrailJpaRepository
import seg3x02.carhms.infrastructure.persistence.springdata.UserAccountJpaRepository
import java.time.Month
import java.util.UUID
import kotlin.jvm.optionals.getOrNull

/*
 * Adaptateurs de persistance : implémentations des interfaces de dépôts du domaine.
 * Chaque dépôt récupère et stocke un agrégat entier et traduit entre le modèle
 * du domaine et le modèle de persistance JPA.
 */

@Component
class JpaHikerRepository(private val jpa: HikerJpaRepository) : HikerRepository {
    override fun find(id: UUID) = jpa.findById(id).getOrNull()?.let(::toDomain)
    override fun findByEmail(email: Email) = jpa.findByEmailIgnoreCase(email.value)?.let(::toDomain)
    override fun findByCertificateNumber(certificateNumber: String) = jpa.findByCertificateNumber(certificateNumber)?.let(::toDomain)
    override fun findAll() = jpa.findAll().map(::toDomain)
    override fun save(hiker: Hiker): Hiker {
        jpa.save(toEntity(hiker))
        return hiker
    }

    private fun toDomain(e: HikerEntity) = Hiker(
        id = e.id,
        email = Email(e.email),
        name = PersonName(e.firstName, e.lastName),
        phone = PhoneNumber(e.phone),
        address = Address(e.street, e.city, e.province, e.postalCode),
        dateOfBirth = e.dateOfBirth,
        emergencyContact = EmergencyContact(e.emergencyContactName, PhoneNumber(e.emergencyContactPhone)),
        skillLevel = e.skillLevel,
        membershipStatus = e.membershipStatus,
        waiver = Waiver(e.waiverAcceptedAt, e.guardianName),
        certification = e.certificateNumber?.let {
            LeaderCertification(it, e.certificationIssueDate!!, e.certificationExpiryDate!!, e.organizerLevel!!)
        }
    )

    private fun toEntity(h: Hiker) = HikerEntity(
        id = h.id,
        email = h.email.value,
        firstName = h.name.firstName,
        lastName = h.name.lastName,
        phone = h.phone.value,
        street = h.address.street,
        city = h.address.city,
        province = h.address.province,
        postalCode = h.address.postalCode,
        dateOfBirth = h.dateOfBirth,
        emergencyContactName = h.emergencyContact.name,
        emergencyContactPhone = h.emergencyContact.phone.value,
        skillLevel = h.skillLevel,
        membershipStatus = h.membershipStatus,
        waiverAcceptedAt = h.waiver.acceptedAt,
        guardianName = h.waiver.guardianName,
        certificateNumber = h.certification?.certificateNumber,
        certificationIssueDate = h.certification?.issueDate,
        certificationExpiryDate = h.certification?.expiryDate,
        organizerLevel = h.certification?.organizerLevel
    )
}

@Component
class JpaInvitationCodeRepository(private val jpa: InvitationCodeJpaRepository) : InvitationCodeRepository {
    override fun find(code: String) = jpa.findById(code).getOrNull()?.let { InvitationCode(it.code, it.usedBy, it.usedAt) }
    override fun findAll() = jpa.findAll().map { InvitationCode(it.code, it.usedBy, it.usedAt) }
    override fun save(code: InvitationCode): InvitationCode {
        jpa.save(InvitationCodeEntity(code.code, code.usedBy, code.usedAt))
        return code
    }
}

@Component
class JpaTrailRepository(
    private val jpa: TrailJpaRepository,
    private val objectMapper: ObjectMapper
) : TrailRepository {
    override fun find(id: UUID) = jpa.findById(id).getOrNull()?.let(::toDomain)
    override fun findByName(name: String) = jpa.findByName(name)?.let(::toDomain)
    override fun findByNccId(nccId: String) = jpa.findByNccId(nccId)?.let(::toDomain)
    override fun findAll() = jpa.findAll().map(::toDomain)
    override fun save(trail: Trail): Trail {
        jpa.save(
            TrailEntity(
                id = trail.id,
                nccId = trail.nccId,
                name = trail.name,
                difficulty = trail.difficulty,
                seasonFirstMonth = trail.season.firstMonth.value,
                seasonLastMonth = trail.season.lastMonth.value,
                startingPointName = trail.startingPoint.name,
                startLatitude = trail.startingPoint.latitude,
                startLongitude = trail.startingPoint.longitude,
                sector = trail.sector,
                hikingAllowed = trail.hikingAllowed,
                routeJson = objectMapper.writeValueAsString(trail.route.map { s -> s.map { listOf(it.latitude, it.longitude) } })
            )
        )
        return trail
    }

    private fun toDomain(e: TrailEntity): Trail {
        val route: List<List<List<Double>>> = objectMapper.readValue(e.routeJson)
        return Trail(
            id = e.id,
            nccId = e.nccId,
            name = e.name,
            difficulty = e.difficulty,
            season = Season(Month.of(e.seasonFirstMonth), Month.of(e.seasonLastMonth)),
            startingPoint = StartingPoint(e.startingPointName, e.startLatitude, e.startLongitude),
            sector = e.sector,
            hikingAllowed = e.hikingAllowed,
            route = route.map { s -> s.map { GeoPoint(it[0], it[1]) } }
        )
    }
}

@Component
class JpaHikeRepository(private val jpa: HikeJpaRepository) : HikeRepository {
    override fun find(id: UUID) = jpa.findById(id).getOrNull()?.let(::toDomain)
    override fun findAll() = jpa.findAll().map(::toDomain)
    override fun save(hike: Hike): Hike {
        jpa.save(toEntity(hike))
        return hike
    }

    private fun toDomain(e: HikeEntity) = Hike(
        id = e.id,
        organizerId = e.organizerId,
        trail = TrailSnapshot(e.trailId, e.trailName, e.trailDifficulty, e.trailStartingPoint, e.trailLatitude, e.trailLongitude),
        title = e.title,
        description = e.description,
        schedule = HikeSchedule(e.startDateTime, e.expectedDurationMinutes, e.registrationDeadline),
        capacity = Capacity(e.capacity),
        status = e.status,
        history = e.history.map { StatusTransition(it.fromStatus, it.toStatus, Actor(it.actorId), it.transitionAt, it.reason) },
        reminderSentAt = e.reminderSentAt,
        meetingPoint = if (e.meetingLatitude != null && e.meetingLongitude != null) GeoPoint(e.meetingLatitude!!, e.meetingLongitude!!) else null
    )

    private fun toEntity(h: Hike) = HikeEntity(
        id = h.id,
        organizerId = h.organizerId,
        trailId = h.trail.trailId,
        trailName = h.trail.name,
        trailDifficulty = h.trail.difficulty,
        trailStartingPoint = h.trail.startingPoint,
        trailLatitude = h.trail.latitude,
        trailLongitude = h.trail.longitude,
        title = h.title,
        description = h.description,
        startDateTime = h.schedule.start,
        expectedDurationMinutes = h.schedule.expectedDurationMinutes,
        registrationDeadline = h.schedule.registrationDeadline,
        capacity = h.capacity.value,
        status = h.status,
        reminderSentAt = h.reminderSentAt,
        meetingLatitude = h.meetingPoint?.latitude,
        meetingLongitude = h.meetingPoint?.longitude,
        history = h.history.map {
            StatusTransitionEmbeddable(it.from, it.to, it.actor.userId, it.at, it.reason)
        }.toMutableList()
    )
}

@Component
class JpaRegistrationRepository(private val jpa: RegistrationJpaRepository) : RegistrationRepository {
    override fun find(id: UUID) = jpa.findById(id).getOrNull()?.let(::toDomain)
    override fun findByHike(hikeId: UUID) = jpa.findByHikeId(hikeId).map(::toDomain)
    override fun findByHiker(hikerId: UUID) = jpa.findByHikerId(hikerId).map(::toDomain)
    override fun save(registration: Registration): Registration {
        jpa.save(
            RegistrationEntity(
                registration.id, registration.hikerId, registration.hikeId,
                registration.registeredAt, registration.status, registration.cancelledAt
            )
        )
        return registration
    }

    private fun toDomain(e: RegistrationEntity) =
        Registration(e.id, e.hikerId, e.hikeId, e.registeredAt, e.status, e.cancelledAt)
}

@Component
class JpaNotificationRepository(private val jpa: NotificationJpaRepository) : NotificationRepository {
    override fun find(id: UUID) = jpa.findById(id).getOrNull()?.let(::toDomain)
    override fun findUnsent() = jpa.findBySentAtIsNull().map(::toDomain)
    override fun save(notification: Notification): Notification {
        jpa.save(
            NotificationEntity(
                id = notification.id,
                recipientId = notification.recipient.hikerId,
                recipientEmail = notification.recipient.email,
                recipientName = notification.recipient.name,
                type = notification.type,
                subject = notification.content.subject,
                body = notification.content.body,
                weatherWarning = notification.content.weatherWarning,
                createdAt = notification.createdAt,
                sentAt = notification.sentAt
            )
        )
        return notification
    }

    private fun toDomain(e: NotificationEntity) = Notification(
        id = e.id,
        recipient = Recipient(e.recipientId, e.recipientEmail, e.recipientName),
        type = e.type,
        content = MessageContent(e.subject, e.body, e.weatherWarning),
        createdAt = e.createdAt,
        sentAt = e.sentAt
    )
}

@Component
class JpaUserAccountRepository(private val jpa: UserAccountJpaRepository) : UserAccountRepository {
    override fun find(id: UUID) = jpa.findById(id).getOrNull()?.let(::toDomain)
    override fun findByEmail(email: String) = jpa.findByEmailIgnoreCase(email)?.let(::toDomain)
    override fun save(account: UserAccount): UserAccount {
        jpa.save(UserAccountEntity(account.id, account.email, account.passwordHash.value, account.roles.toMutableSet()))
        return account
    }

    private fun toDomain(e: UserAccountEntity) = UserAccount(e.id, e.email, PasswordHash(e.passwordHash), e.roles.toSet())
}
