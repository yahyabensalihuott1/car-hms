package seg3x02.carhms.domain.hiker.entities

import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hiker.valueobjects.Address
import seg3x02.carhms.domain.hiker.valueobjects.Email
import seg3x02.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3x02.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3x02.carhms.domain.hiker.valueobjects.PersonName
import seg3x02.carhms.domain.hiker.valueobjects.PhoneNumber
import seg3x02.carhms.domain.hiker.valueobjects.Waiver
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.util.UUID

/** Racine de l'agrégat Randonneur. */
class Hiker(
    val id: UUID,
    val email: Email,
    name: PersonName,
    phone: PhoneNumber,
    address: Address,
    val dateOfBirth: LocalDate,
    emergencyContact: EmergencyContact,
    skillLevel: SkillLevel,
    membershipStatus: MembershipStatus,
    val waiver: Waiver,
    certification: LeaderCertification? = null
) {
    var name = name; private set
    var phone = phone; private set
    var address = address; private set
    var emergencyContact = emergencyContact; private set
    var skillLevel = skillLevel; private set
    var membershipStatus = membershipStatus; private set
    var certification = certification; private set

    init {
        if (isMinorOn(waiver.acceptedAt.toLocalDate()) && waiver.guardianName.isNullOrBlank()) {
            throw BusinessRuleException("Un mineur doit avoir un tuteur légal qui accepte la décharge")
        }
    }

    fun isMinorOn(date: LocalDate): Boolean = Period.between(dateOfBirth, date).years < 18

    val isActiveMember: Boolean get() = membershipStatus == MembershipStatus.ACTIVE

    fun updateProfile(name: PersonName, phone: PhoneNumber, address: Address, emergencyContact: EmergencyContact) {
        this.name = name
        this.phone = phone
        this.address = address
        this.emergencyContact = emergencyContact
    }

    fun changeMembershipStatus(status: MembershipStatus) {
        membershipStatus = status
    }

    fun changeSkillLevel(level: SkillLevel) {
        skillLevel = level
    }

    fun recordCertification(certification: LeaderCertification) {
        this.certification = certification
    }

    /** Vrai si le randonneur peut organiser une randonnée de cette difficulté à cette date. */
    fun canOrganize(difficulty: TrailDifficulty, on: LocalDate): Boolean {
        val cert = certification ?: return false
        return isActiveMember && cert.isValidOn(on) && difficulty.isAtMost(cert.organizerLevel)
    }
}

/** Entité interne à l'agrégat Randonneur, identifiée par son numéro de certificat. */
class LeaderCertification(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: TrailDifficulty
) {
    init {
        if (certificateNumber.isBlank()) throw BusinessRuleException("Numéro de certificat manquant")
        if (!expiryDate.isAfter(issueDate)) throw BusinessRuleException("L'expiration doit suivre la délivrance")
    }

    fun isValidOn(date: LocalDate): Boolean = !date.isBefore(issueDate) && !date.isAfter(expiryDate)
}

/** Racine de l'agrégat Code d'invitation (à usage unique). */
class InvitationCode(val code: String, usedBy: UUID? = null, usedAt: LocalDateTime? = null) {
    var usedBy = usedBy; private set
    var usedAt = usedAt; private set

    val isUsed: Boolean get() = usedBy != null

    fun markUsed(hikerId: UUID, at: LocalDateTime) {
        if (isUsed) throw BusinessRuleException("Code d'invitation déjà utilisé")
        usedBy = hikerId
        usedAt = at
    }
}
