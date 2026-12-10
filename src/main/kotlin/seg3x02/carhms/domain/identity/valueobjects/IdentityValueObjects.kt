package seg3x02.carhms.domain.identity.valueobjects

enum class Role { HIKER, ORGANIZER, ADMINISTRATOR }

/** Mot de passe haché ; le mot de passe en clair ne traverse jamais le domaine. */
data class PasswordHash(val value: String) {
    init {
        require(value.isNotBlank()) { "Hachage vide" }
    }
}
