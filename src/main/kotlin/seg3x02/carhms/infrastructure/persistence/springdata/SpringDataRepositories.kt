package seg3x02.carhms.infrastructure.persistence.springdata

import org.springframework.data.jpa.repository.JpaRepository
import seg3x02.carhms.infrastructure.persistence.entities.HikeEntity
import seg3x02.carhms.infrastructure.persistence.entities.HikerEntity
import seg3x02.carhms.infrastructure.persistence.entities.InvitationCodeEntity
import seg3x02.carhms.infrastructure.persistence.entities.NotificationEntity
import seg3x02.carhms.infrastructure.persistence.entities.RegistrationEntity
import seg3x02.carhms.infrastructure.persistence.entities.TrailEntity
import seg3x02.carhms.infrastructure.persistence.entities.UserAccountEntity
import java.util.UUID

interface HikerJpaRepository : JpaRepository<HikerEntity, UUID> {
    fun findByEmailIgnoreCase(email: String): HikerEntity?
    fun findByCertificateNumber(certificateNumber: String): HikerEntity?
}

interface InvitationCodeJpaRepository : JpaRepository<InvitationCodeEntity, String>

interface TrailJpaRepository : JpaRepository<TrailEntity, UUID> {
    fun findByName(name: String): TrailEntity?
    fun findByNccId(nccId: String): TrailEntity?
}

interface HikeJpaRepository : JpaRepository<HikeEntity, UUID>

interface RegistrationJpaRepository : JpaRepository<RegistrationEntity, UUID> {
    fun findByHikeId(hikeId: UUID): List<RegistrationEntity>
    fun findByHikerId(hikerId: UUID): List<RegistrationEntity>
}

interface NotificationJpaRepository : JpaRepository<NotificationEntity, UUID> {
    fun findBySentAtIsNull(): List<NotificationEntity>
}

interface UserAccountJpaRepository : JpaRepository<UserAccountEntity, UUID> {
    fun findByEmailIgnoreCase(email: String): UserAccountEntity?
}
