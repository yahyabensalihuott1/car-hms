package seg3x02.carhms.domain.identity.facade

import seg3x02.carhms.domain.identity.entities.UserAccount
import seg3x02.carhms.domain.identity.valueobjects.PasswordHash
import seg3x02.carhms.domain.identity.valueobjects.Role
import java.time.LocalDateTime
import java.util.UUID

/** Opérations du sous-domaine Identité et accès offertes à la couche application. */
interface IdentityFacade {
    fun createAccount(userId: UUID, email: String, passwordHash: PasswordHash, roles: Set<Role>, now: LocalDateTime)
    fun hasRole(userId: UUID, role: Role): Boolean
    fun getAccount(userId: UUID): UserAccount?
    fun findAccountByEmail(email: String): UserAccount?
    fun grantRole(userId: UUID, role: Role, now: LocalDateTime)
    fun changePassword(userId: UUID, passwordHash: PasswordHash, now: LocalDateTime)
}
