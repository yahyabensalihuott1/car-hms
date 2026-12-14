package seg3x02.carhms.stubs

import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hike.repositories.HikeRepository
import seg3x02.carhms.domain.hiker.entities.Hiker
import seg3x02.carhms.domain.hiker.entities.InvitationCode
import seg3x02.carhms.domain.hiker.repositories.HikerRepository
import seg3x02.carhms.domain.hiker.repositories.InvitationCodeRepository
import seg3x02.carhms.domain.hiker.valueobjects.Email
import seg3x02.carhms.domain.identity.entities.UserAccount
import seg3x02.carhms.domain.identity.repositories.UserAccountRepository
import seg3x02.carhms.domain.notification.entities.Notification
import seg3x02.carhms.domain.notification.repositories.NotificationRepository
import seg3x02.carhms.domain.registration.entities.Registration
import seg3x02.carhms.domain.registration.repositories.RegistrationRepository
import seg3x02.carhms.domain.trail.entities.Trail
import seg3x02.carhms.domain.trail.repositories.TrailRepository
import java.util.UUID

/** Dépôts en mémoire (stubs) ; les implémentations persistantes viendront au livrable 3. */

class HikerRepositoryStub : HikerRepository {
    val hikers = linkedMapOf<UUID, Hiker>()
    override fun find(id: UUID) = hikers[id]
    override fun findByEmail(email: Email) = hikers.values.firstOrNull { it.email == email }
    override fun findByCertificateNumber(certificateNumber: String) =
        hikers.values.firstOrNull { it.certification?.certificateNumber == certificateNumber }
    override fun findAll() = hikers.values.toList()
    override fun save(hiker: Hiker): Hiker { hikers[hiker.id] = hiker; return hiker }
}

class InvitationCodeRepositoryStub : InvitationCodeRepository {
    val codes = linkedMapOf<String, InvitationCode>()
    override fun find(code: String) = codes[code]
    override fun findAll() = codes.values.toList()
    override fun save(code: InvitationCode): InvitationCode { codes[code.code] = code; return code }
}

class TrailRepositoryStub : TrailRepository {
    val trails = linkedMapOf<UUID, Trail>()
    override fun find(id: UUID) = trails[id]
    override fun findByName(name: String) = trails.values.firstOrNull { it.name == name }
    override fun findByNccId(nccId: String) = trails.values.firstOrNull { it.nccId == nccId }
    override fun findAll() = trails.values.toList()
    override fun save(trail: Trail): Trail { trails[trail.id] = trail; return trail }
}

class HikeRepositoryStub : HikeRepository {
    val hikes = linkedMapOf<UUID, Hike>()
    override fun find(id: UUID) = hikes[id]
    override fun findAll() = hikes.values.toList()
    override fun save(hike: Hike): Hike { hikes[hike.id] = hike; return hike }
}

class RegistrationRepositoryStub : RegistrationRepository {
    val registrations = linkedMapOf<UUID, Registration>()
    override fun find(id: UUID) = registrations[id]
    override fun findByHike(hikeId: UUID) = registrations.values.filter { it.hikeId == hikeId }
    override fun findByHiker(hikerId: UUID) = registrations.values.filter { it.hikerId == hikerId }
    override fun save(registration: Registration): Registration {
        registrations[registration.id] = registration
        return registration
    }
}

class NotificationRepositoryStub : NotificationRepository {
    val notifications = linkedMapOf<UUID, Notification>()
    override fun find(id: UUID) = notifications[id]
    override fun findUnsent() = notifications.values.filter { it.sentAt == null }
    override fun save(notification: Notification): Notification {
        notifications[notification.id] = notification
        return notification
    }
}

class UserAccountRepositoryStub : UserAccountRepository {
    val accounts = linkedMapOf<UUID, UserAccount>()
    override fun find(id: UUID) = accounts[id]
    override fun findByEmail(email: String) = accounts.values.firstOrNull { it.email == email }
    override fun save(account: UserAccount): UserAccount { accounts[account.id] = account; return account }
}
