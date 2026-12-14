package seg3x02.carhms.domain.registration.services

import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.registration.entities.Registration
import seg3x02.carhms.domain.registration.valueobjects.HikeOffering
import seg3x02.carhms.domain.registration.valueobjects.ParticipantProfile
import seg3x02.carhms.domain.registration.valueobjects.RegistrationStatus

/** Service de domaine : règles d'admissibilité à une randonnée. */
class EligibilityPolicy {
    fun check(participant: ParticipantProfile, offering: HikeOffering, existing: List<Registration>) {
        if (participant.hikerId == offering.organizerId) throw BusinessRuleException("L'organisateur ne s'inscrit pas à sa propre randonnée")
        if (!participant.activeMember) throw BusinessRuleException("L'adhésion doit être active")
        if (!participant.skillLevel.canAttempt(offering.difficulty)) throw BusinessRuleException("Randonnée trop difficile")
        if (!offering.acceptsRegistrationChanges) throw BusinessRuleException("La randonnée n'accepte plus d'inscriptions")
        if (existing.any { it.isActive && it.belongsTo(participant.hikerId) }) throw BusinessRuleException("Déjà inscrit")
    }
}

/** Service de domaine : liste d'attente ordonnée par heure d'inscription. */
class WaitlistService {
    fun waitlist(registrations: List<Registration>): List<Registration> =
        registrations.filter { it.status == RegistrationStatus.WAITLISTED }.sortedBy { it.registeredAt }

    fun positionOf(registration: Registration, registrations: List<Registration>): Int? =
        waitlist(registrations).indexOfFirst { it.id == registration.id }.takeIf { it >= 0 }?.plus(1)

    fun next(registrations: List<Registration>): Registration? = waitlist(registrations).firstOrNull()

    fun confirmedCount(registrations: List<Registration>): Int =
        registrations.count { it.status == RegistrationStatus.CONFIRMED }
}
