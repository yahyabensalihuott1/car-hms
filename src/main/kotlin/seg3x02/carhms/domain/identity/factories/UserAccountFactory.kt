package seg3x02.carhms.domain.identity.factories

import seg3x02.carhms.domain.identity.entities.UserAccount
import seg3x02.carhms.domain.identity.valueobjects.PasswordHash
import seg3x02.carhms.domain.identity.valueobjects.Role
import java.util.UUID

interface UserAccountFactory {
    fun createAccount(userId: UUID, email: String, passwordHash: PasswordHash, roles: Set<Role>): UserAccount
}
