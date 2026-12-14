package seg3x02.carhms.domain.identity.facade.implementation

import seg3x02.carhms.domain.common.events.DomainEventEmitter
import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.identity.entities.UserAccount
import seg3x02.carhms.domain.identity.events.PasswordChanged
import seg3x02.carhms.domain.identity.events.RoleGranted
import seg3x02.carhms.domain.identity.events.UserAccountCreated
import seg3x02.carhms.domain.identity.facade.IdentityFacade
import seg3x02.carhms.domain.identity.factories.UserAccountFactory
import seg3x02.carhms.domain.identity.repositories.UserAccountRepository
import seg3x02.carhms.domain.identity.valueobjects.PasswordHash
import seg3x02.carhms.domain.identity.valueobjects.Role
import java.time.LocalDateTime
import java.util.UUID

class IdentityFacadeImpl(
    private val accountFactory: UserAccountFactory,
    private val accountRepository: UserAccountRepository,
    private val eventEmitter: DomainEventEmitter
) : IdentityFacade {

    override fun createAccount(userId: UUID, email: String, passwordHash: PasswordHash, roles: Set<Role>, now: LocalDateTime) {
        val normalized = email.trim().lowercase()
        if (accountRepository.findByEmail(normalized) != null) throw BusinessRuleException("Compte déjà existant")
        val account = accountFactory.createAccount(userId, normalized, passwordHash, roles)
        accountRepository.save(account)
        eventEmitter.emit(UserAccountCreated(userId, normalized, now))
    }

    override fun hasRole(userId: UUID, role: Role): Boolean =
        accountRepository.find(userId)?.hasRole(role) ?: false

    override fun getAccount(userId: UUID): UserAccount? = accountRepository.find(userId)

    override fun findAccountByEmail(email: String): UserAccount? = accountRepository.findByEmail(email.trim().lowercase())

    override fun grantRole(userId: UUID, role: Role, now: LocalDateTime) {
        val account = load(userId)
        if (account.grant(role)) {
            accountRepository.save(account)
            eventEmitter.emit(RoleGranted(userId, role, now))
        }
    }

    override fun changePassword(userId: UUID, passwordHash: PasswordHash, now: LocalDateTime) {
        val account = load(userId)
        account.changePassword(passwordHash)
        accountRepository.save(account)
        eventEmitter.emit(PasswordChanged(userId, now))
    }

    private fun load(userId: UUID): UserAccount =
        accountRepository.find(userId) ?: throw BusinessRuleException("Compte inconnu")
}
