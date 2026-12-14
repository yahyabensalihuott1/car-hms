package seg3x02.carhms.domain.hiker.facade

import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hiker.entities.Hiker
import seg3x02.carhms.domain.hiker.entities.InvitationCode
import seg3x02.carhms.domain.hiker.valueobjects.Address
import seg3x02.carhms.domain.hiker.valueobjects.Email
import seg3x02.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3x02.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3x02.carhms.domain.hiker.valueobjects.PersonName
import seg3x02.carhms.domain.hiker.valueobjects.PhoneNumber
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/** Opérations du sous-domaine Randonneurs offertes à la couche application. */
interface HikerFacade {
    fun registerHiker(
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
    ): UUID

    fun getHiker(hikerId: UUID): Hiker?

    fun allHikers(): List<Hiker>

    fun issueInvitationCode(code: String, now: LocalDateTime)

    fun invitationCodes(): List<InvitationCode>

    fun canOrganize(hikerId: UUID, difficulty: TrailDifficulty, on: LocalDate): Boolean

    fun updateProfile(
        hikerId: UUID,
        name: PersonName,
        phone: PhoneNumber,
        address: Address,
        emergencyContact: EmergencyContact,
        now: LocalDateTime
    )

    fun changeMembershipStatus(hikerId: UUID, status: MembershipStatus, now: LocalDateTime)

    fun changeSkillLevel(hikerId: UUID, level: SkillLevel, now: LocalDateTime)

    fun recordLeaderCertification(
        hikerId: UUID,
        certificateNumber: String,
        issueDate: LocalDate,
        expiryDate: LocalDate,
        organizerLevel: TrailDifficulty,
        now: LocalDateTime
    )
}
