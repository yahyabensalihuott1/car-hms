package seg3x02.carhms.domain.registration.facade.implementation

import seg3x02.carhms.domain.common.events.DomainEventEmitter
import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.registration.entities.Registration
import seg3x02.carhms.domain.registration.events.HikerSignedUp
import seg3x02.carhms.domain.registration.events.HikerWaitlisted
import seg3x02.carhms.domain.registration.events.RegistrationCancelled
import seg3x02.carhms.domain.registration.events.WaitlistedHikerPromoted
import seg3x02.carhms.domain.registration.facade.RegistrationFacade
import seg3x02.carhms.domain.registration.factories.RegistrationFactory
import seg3x02.carhms.domain.registration.repositories.RegistrationRepository
import seg3x02.carhms.domain.registration.services.EligibilityPolicy
import seg3x02.carhms.domain.registration.services.WaitlistService
import seg3x02.carhms.domain.registration.valueobjects.CancellationOutcome
import seg3x02.carhms.domain.registration.valueobjects.HikeOffering
import seg3x02.carhms.domain.registration.valueobjects.ParticipantProfile
import seg3x02.carhms.domain.registration.valueobjects.RegistrationStatus
import seg3x02.carhms.domain.registration.valueobjects.SignUpOutcome
import java.time.LocalDateTime
import java.util.UUID

class RegistrationFacadeImpl(
    private val registrationFactory: RegistrationFactory,
    private val registrationRepository: RegistrationRepository,
    private val eventEmitter: DomainEventEmitter,
    private val eligibilityPolicy: EligibilityPolicy = EligibilityPolicy(),
    private val waitlistService: WaitlistService = WaitlistService()
) : RegistrationFacade {

    override fun signUp(participant: ParticipantProfile, offering: HikeOffering, now: LocalDateTime): SignUpOutcome {
        val existing = registrationRepository.findByHike(offering.hikeId)
        eligibilityPolicy.check(participant, offering, existing)

        val confirmed = waitlistService.confirmedCount(existing)
        return if (confirmed < offering.capacity) {
            val registration = registrationFactory.createRegistration(
                participant.hikerId, offering.hikeId, RegistrationStatus.CONFIRMED, now
            )
            registrationRepository.save(registration)
            eventEmitter.emit(HikerSignedUp(registration.id, registration.hikerId, registration.hikeId, now))
            SignUpOutcome(registration, null, confirmed + 1 == offering.capacity)
        } else {
            val registration = registrationFactory.createRegistration(
                participant.hikerId, offering.hikeId, RegistrationStatus.WAITLISTED, now
            )
            registrationRepository.save(registration)
            val position = waitlistService.positionOf(registration, existing + registration)!!
            eventEmitter.emit(HikerWaitlisted(registration.id, registration.hikerId, registration.hikeId, position, now))
            SignUpOutcome(registration, position, false)
        }
    }

    override fun getRegistration(registrationId: UUID): Registration? = registrationRepository.find(registrationId)

    override fun cancelRegistration(
        registrationId: UUID,
        requesterId: UUID,
        offering: HikeOffering,
        now: LocalDateTime
    ): CancellationOutcome {
        val registration = registrationRepository.find(registrationId)
            ?: throw BusinessRuleException("Inscription inconnue")
        if (!registration.belongsTo(requesterId)) throw BusinessRuleException("Inscription d'un autre randonneur")
        if (!offering.acceptsRegistrationChanges) throw BusinessRuleException("Date limite passée ou randonnée fermée")

        val wasConfirmed = registration.status == RegistrationStatus.CONFIRMED
        registration.cancel(now)
        registrationRepository.save(registration)
        eventEmitter.emit(RegistrationCancelled(registration.id, registration.hikerId, registration.hikeId, now))

        var promoted: Registration? = null
        if (wasConfirmed) {
            promoted = waitlistService.next(registrationRepository.findByHike(registration.hikeId))
            promoted?.let {
                it.promote()
                registrationRepository.save(it)
                eventEmitter.emit(WaitlistedHikerPromoted(it.id, it.hikerId, it.hikeId, now))
            }
        }
        return CancellationOutcome(registration, promoted, wasConfirmed && promoted == null)
    }

    override fun cancelAllForHike(hikeId: UUID, now: LocalDateTime): List<Registration> =
        registrationRepository.findByHike(hikeId).filter { it.isActive }.onEach {
            it.cancel(now)
            registrationRepository.save(it)
            eventEmitter.emit(RegistrationCancelled(it.id, it.hikerId, it.hikeId, now))
        }

    override fun confirmedRegistrations(hikeId: UUID): List<Registration> =
        registrationRepository.findByHike(hikeId).filter { it.status == RegistrationStatus.CONFIRMED }

    override fun countConfirmed(hikeId: UUID): Int =
        waitlistService.confirmedCount(registrationRepository.findByHike(hikeId))

    override fun registrationsOfHiker(hikerId: UUID): List<Registration> =
        registrationRepository.findByHiker(hikerId).sortedByDescending { it.registeredAt }

    override fun countWaitlisted(hikeId: UUID): Int =
        waitlistService.waitlist(registrationRepository.findByHike(hikeId)).size

    override fun activeRegistrations(hikeId: UUID): List<Registration> {
        val all = registrationRepository.findByHike(hikeId)
        return all.filter { it.status == RegistrationStatus.CONFIRMED }.sortedBy { it.registeredAt } + waitlistService.waitlist(all)
    }

    override fun waitlistPosition(registrationId: UUID): Int? {
        val registration = registrationRepository.find(registrationId) ?: return null
        return waitlistService.positionOf(registration, registrationRepository.findByHike(registration.hikeId))
    }
}
