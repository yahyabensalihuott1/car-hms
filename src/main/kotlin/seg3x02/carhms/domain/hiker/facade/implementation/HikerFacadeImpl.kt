package seg3x02.carhms.domain.hiker.facade.implementation

import seg3x02.carhms.domain.common.events.DomainEventEmitter
import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hiker.entities.Hiker
import seg3x02.carhms.domain.hiker.entities.InvitationCode
import seg3x02.carhms.domain.hiker.events.InvitationCodeIssued
import seg3x02.carhms.domain.hiker.events.HikerProfileUpdated
import seg3x02.carhms.domain.hiker.events.HikerRegistered
import seg3x02.carhms.domain.hiker.events.InvitationCodeUsed
import seg3x02.carhms.domain.hiker.events.LeaderCertificationRecorded
import seg3x02.carhms.domain.hiker.events.MembershipStatusChanged
import seg3x02.carhms.domain.hiker.events.SkillLevelChanged
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.hiker.factories.HikerFactory
import seg3x02.carhms.domain.hiker.repositories.HikerRepository
import seg3x02.carhms.domain.hiker.repositories.InvitationCodeRepository
import seg3x02.carhms.domain.hiker.valueobjects.Address
import seg3x02.carhms.domain.hiker.valueobjects.Email
import seg3x02.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3x02.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3x02.carhms.domain.hiker.valueobjects.PersonName
import seg3x02.carhms.domain.hiker.valueobjects.PhoneNumber
import seg3x02.carhms.domain.hiker.valueobjects.Waiver
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class HikerFacadeImpl(
    private val hikerFactory: HikerFactory,
    private val hikerRepository: HikerRepository,
    private val invitationCodeRepository: InvitationCodeRepository,
    private val eventEmitter: DomainEventEmitter
) : HikerFacade {

    override fun registerHiker(
        invitationCode: String,
        email: Email,
        name: PersonName,
        phone: PhoneNumber,
        address: Address,
        dateOfBirth: LocalDate,
        emergencyContact: EmergencyContact,
        skillLevel: SkillLevel,
        waiverAccepted: Boolean,
        guardianName: String?,
        now: LocalDateTime
    ): UUID {
        val code = invitationCodeRepository.find(invitationCode)
            ?: throw BusinessRuleException("Code d'invitation inconnu")
        if (code.isUsed) throw BusinessRuleException("Code d'invitation déjà utilisé")
        if (hikerRepository.findByEmail(email) != null) throw BusinessRuleException("Courriel déjà utilisé")
        if (!waiverAccepted) throw BusinessRuleException("La décharge doit être acceptée")

        val hiker = hikerFactory.createHiker(
            email, name, phone, address, dateOfBirth, emergencyContact, skillLevel,
            Waiver(now, guardianName?.takeIf { it.isNotBlank() })
        )
        hikerRepository.save(hiker)
        code.markUsed(hiker.id, now)
        invitationCodeRepository.save(code)

        eventEmitter.emit(HikerRegistered(hiker.id, email.value, hiker.waiver.guardianName, now))
        eventEmitter.emit(InvitationCodeUsed(code.code, hiker.id, now))
        return hiker.id
    }

    override fun getHiker(hikerId: UUID): Hiker? = hikerRepository.find(hikerId)

    override fun allHikers(): List<Hiker> = hikerRepository.findAll().sortedBy { it.name.lastName + " " + it.name.firstName }

    override fun issueInvitationCode(code: String, now: LocalDateTime) {
        if (code.isBlank()) throw BusinessRuleException("Code vide")
        if (invitationCodeRepository.find(code) != null) throw BusinessRuleException("Code déjà existant")
        invitationCodeRepository.save(InvitationCode(code))
        eventEmitter.emit(InvitationCodeIssued(code, now))
    }

    override fun invitationCodes(): List<InvitationCode> = invitationCodeRepository.findAll().sortedBy { it.code }

    override fun canOrganize(hikerId: UUID, difficulty: TrailDifficulty, on: LocalDate): Boolean =
        hikerRepository.find(hikerId)?.canOrganize(difficulty, on) ?: false

    override fun updateProfile(
        hikerId: UUID,
        name: PersonName,
        phone: PhoneNumber,
        address: Address,
        emergencyContact: EmergencyContact,
        now: LocalDateTime
    ) {
        val hiker = load(hikerId)
        hiker.updateProfile(name, phone, address, emergencyContact)
        hikerRepository.save(hiker)
        eventEmitter.emit(HikerProfileUpdated(hikerId, now))
    }

    override fun changeMembershipStatus(hikerId: UUID, status: MembershipStatus, now: LocalDateTime) {
        val hiker = load(hikerId)
        val previous = hiker.membershipStatus
        hiker.changeMembershipStatus(status)
        hikerRepository.save(hiker)
        eventEmitter.emit(MembershipStatusChanged(hikerId, previous, status, now))
    }

    override fun changeSkillLevel(hikerId: UUID, level: SkillLevel, now: LocalDateTime) {
        val hiker = load(hikerId)
        val previous = hiker.skillLevel
        hiker.changeSkillLevel(level)
        hikerRepository.save(hiker)
        eventEmitter.emit(SkillLevelChanged(hikerId, previous, level, now))
    }

    override fun recordLeaderCertification(
        hikerId: UUID,
        certificateNumber: String,
        issueDate: LocalDate,
        expiryDate: LocalDate,
        organizerLevel: TrailDifficulty,
        now: LocalDateTime
    ) {
        val hiker = load(hikerId)
        val holder = hikerRepository.findByCertificateNumber(certificateNumber)
        if (holder != null && holder.id != hikerId) throw BusinessRuleException("Numéro de certificat déjà utilisé")
        val certification = hikerFactory.createLeaderCertification(certificateNumber, issueDate, expiryDate, organizerLevel)
        hiker.recordCertification(certification)
        hikerRepository.save(hiker)
        eventEmitter.emit(LeaderCertificationRecorded(hikerId, certificateNumber, organizerLevel, now))
    }

    private fun load(hikerId: UUID): Hiker =
        hikerRepository.find(hikerId) ?: throw BusinessRuleException("Randonneur inconnu")
}
