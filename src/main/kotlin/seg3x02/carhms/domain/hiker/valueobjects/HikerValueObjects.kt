package seg3x02.carhms.domain.hiker.valueobjects

import java.time.LocalDateTime

data class Email(val value: String) {
    init {
        require(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(value)) { "Courriel invalide" }
    }
}

data class PersonName(val firstName: String, val lastName: String) {
    init {
        require(firstName.isNotBlank() && lastName.isNotBlank()) { "Nom incomplet" }
    }

    val fullName: String get() = "$firstName $lastName"
}

data class PhoneNumber(val value: String) {
    init {
        require(Regex("^\\+?[0-9][0-9 ().-]{6,18}[0-9]$").matches(value)) { "Téléphone invalide" }
    }
}

data class Address(val street: String, val city: String, val province: String, val postalCode: String) {
    init {
        require(listOf(street, city, province, postalCode).all { it.isNotBlank() }) { "Adresse incomplète" }
    }
}

data class EmergencyContact(val name: String, val phone: PhoneNumber) {
    init {
        require(name.isNotBlank()) { "Nom de la personne-ressource manquant" }
    }
}

enum class MembershipStatus { ACTIVE, EXPIRED, SUSPENDED }

/** Acceptation de la décharge de responsabilité ; guardianName est requis pour un mineur. */
data class Waiver(val acceptedAt: LocalDateTime, val guardianName: String? = null)
