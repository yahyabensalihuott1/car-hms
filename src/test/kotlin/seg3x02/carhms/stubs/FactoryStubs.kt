package seg3x02.carhms.stubs

import seg3x02.carhms.domain.common.valueobjects.Actor
import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hike.factories.HikeFactory
import seg3x02.carhms.domain.hike.valueobjects.Capacity
import seg3x02.carhms.domain.hike.valueobjects.HikeSchedule
import seg3x02.carhms.domain.hike.valueobjects.HikeStatus
import seg3x02.carhms.domain.hike.valueobjects.TrailSnapshot
import seg3x02.carhms.domain.hiker.entities.Hiker
import seg3x02.carhms.domain.hiker.entities.LeaderCertification
import seg3x02.carhms.domain.hiker.factories.HikerFactory
import seg3x02.carhms.domain.hiker.valueobjects.Address
import seg3x02.carhms.domain.hiker.valueobjects.Email
import seg3x02.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3x02.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3x02.carhms.domain.hiker.valueobjects.PersonName
import seg3x02.carhms.domain.hiker.valueobjects.PhoneNumber
import seg3x02.carhms.domain.hiker.valueobjects.Waiver
import seg3x02.carhms.domain.identity.entities.UserAccount
import seg3x02.carhms.domain.identity.factories.UserAccountFactory
import seg3x02.carhms.domain.identity.valueobjects.PasswordHash
import seg3x02.carhms.domain.identity.valueobjects.Role
import seg3x02.carhms.domain.notification.entities.Notification
import seg3x02.carhms.domain.notification.factories.NotificationFactory
import seg3x02.carhms.domain.notification.valueobjects.MessageContent
import seg3x02.carhms.domain.notification.valueobjects.NotificationType
import seg3x02.carhms.domain.notification.valueobjects.Recipient
import seg3x02.carhms.domain.registration.entities.Registration
import seg3x02.carhms.domain.registration.factories.RegistrationFactory
import seg3x02.carhms.domain.registration.valueobjects.RegistrationStatus
import seg3x02.carhms.domain.trail.entities.Trail
import seg3x02.carhms.domain.trail.factories.TrailFactory
import seg3x02.carhms.domain.trail.valueobjects.Season
import seg3x02.carhms.domain.trail.valueobjects.StartingPoint
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/** Fabriques (stubs) : génèrent des identifiants aléatoires et construisent les agrégats. */

class HikerFactoryStub : HikerFactory {
    override fun createHiker(
        email: Email, name: PersonName, phone: PhoneNumber, address: Address, dateOfBirth: LocalDate,
        emergencyContact: EmergencyContact, skillLevel: SkillLevel, waiver: Waiver
    ) = Hiker(
        UUID.randomUUID(), email, name, phone, address, dateOfBirth, emergencyContact,
        skillLevel, MembershipStatus.ACTIVE, waiver
    )

    override fun createLeaderCertification(
        certificateNumber: String, issueDate: LocalDate, expiryDate: LocalDate, organizerLevel: TrailDifficulty
    ) = LeaderCertification(certificateNumber, issueDate, expiryDate, organizerLevel)
}

class TrailFactoryStub : TrailFactory {
    override fun createTrail(
        nccId: String, name: String, difficulty: TrailDifficulty, season: Season,
        startingPoint: StartingPoint, sector: String, hikingAllowed: Boolean, route: List<List<GeoPoint>>
    ) = Trail(UUID.randomUUID(), nccId, name, difficulty, season, startingPoint, sector, hikingAllowed, route)
}

class HikeFactoryStub : HikeFactory {
    override fun createHike(
        organizerId: UUID, trail: TrailSnapshot, title: String, description: String,
        schedule: HikeSchedule, capacity: Capacity, meetingPoint: GeoPoint?, now: LocalDateTime
    ): Hike {
        val hike = Hike(
            UUID.randomUUID(), organizerId, trail, title, description, schedule, capacity, HikeStatus.OPEN,
            meetingPoint = meetingPoint
        )
        hike.recordCreation(Actor.user(organizerId), now)
        return hike
    }
}

class RegistrationFactoryStub : RegistrationFactory {
    override fun createRegistration(hikerId: UUID, hikeId: UUID, status: RegistrationStatus, now: LocalDateTime) =
        Registration(UUID.randomUUID(), hikerId, hikeId, now, status)
}

class NotificationFactoryStub : NotificationFactory {
    override fun createNotification(recipient: Recipient, type: NotificationType, content: MessageContent, now: LocalDateTime) =
        Notification(UUID.randomUUID(), recipient, type, content, now)
}

class UserAccountFactoryStub : UserAccountFactory {
    override fun createAccount(userId: UUID, email: String, passwordHash: PasswordHash, roles: Set<Role>) =
        UserAccount(userId, email, passwordHash, roles)
}
