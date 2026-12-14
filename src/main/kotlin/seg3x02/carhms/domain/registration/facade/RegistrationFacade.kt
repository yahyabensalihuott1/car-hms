package seg3x02.carhms.domain.registration.facade

import seg3x02.carhms.domain.registration.entities.Registration
import seg3x02.carhms.domain.registration.valueobjects.CancellationOutcome
import seg3x02.carhms.domain.registration.valueobjects.HikeOffering
import seg3x02.carhms.domain.registration.valueobjects.ParticipantProfile
import seg3x02.carhms.domain.registration.valueobjects.SignUpOutcome
import java.time.LocalDateTime
import java.util.UUID

/** Opérations du sous-domaine Inscriptions offertes à la couche application. */
interface RegistrationFacade {
    fun signUp(participant: ParticipantProfile, offering: HikeOffering, now: LocalDateTime): SignUpOutcome

    fun getRegistration(registrationId: UUID): Registration?

    fun cancelRegistration(
        registrationId: UUID,
        requesterId: UUID,
        offering: HikeOffering,
        now: LocalDateTime
    ): CancellationOutcome

    /** Annule toutes les inscriptions actives d'une randonnée annulée et les retourne. */
    fun cancelAllForHike(hikeId: UUID, now: LocalDateTime): List<Registration>

    fun confirmedRegistrations(hikeId: UUID): List<Registration>

    fun countConfirmed(hikeId: UUID): Int

    fun countWaitlisted(hikeId: UUID): Int

    /** Inscriptions actives d'une randonnée : confirmées, puis liste d'attente dans l'ordre. */
    fun activeRegistrations(hikeId: UUID): List<Registration>

    fun waitlistPosition(registrationId: UUID): Int?

    fun registrationsOfHiker(hikerId: UUID): List<Registration>
}
