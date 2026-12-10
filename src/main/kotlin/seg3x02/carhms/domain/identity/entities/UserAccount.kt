package seg3x02.carhms.domain.identity.entities

import seg3x02.carhms.domain.identity.valueobjects.PasswordHash
import seg3x02.carhms.domain.identity.valueobjects.Role
import java.util.UUID

/**
 * Racine de l'agrégat Compte utilisateur. Pour un randonneur, l'id du compte
 * est l'id du randonneur ; un administrateur peut ne pas avoir de profil de randonneur.
 */
class UserAccount(
    val id: UUID,
    val email: String,
    passwordHash: PasswordHash,
    roles: Set<Role>
) {
    var passwordHash = passwordHash; private set
    private val grantedRoles = roles.toMutableSet()
    val roles: Set<Role> get() = grantedRoles.toSet()

    fun hasRole(role: Role): Boolean = role in grantedRoles

    /** Retourne vrai si le rôle est nouveau. */
    fun grant(role: Role): Boolean = grantedRoles.add(role)

    fun changePassword(hash: PasswordHash) {
        passwordHash = hash
    }
}
