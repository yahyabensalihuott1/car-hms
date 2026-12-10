package seg3x02.carhms.domain.hiker.factories

import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hiker.entities.Hiker
import seg3x02.carhms.domain.hiker.entities.LeaderCertification
import seg3x02.carhms.domain.hiker.valueobjects.Address
import seg3x02.carhms.domain.hiker.valueobjects.Email
import seg3x02.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3x02.carhms.domain.hiker.valueobjects.PersonName
import seg3x02.carhms.domain.hiker.valueobjects.PhoneNumber
import seg3x02.carhms.domain.hiker.valueobjects.Waiver
import java.time.LocalDate

interface HikerFactory {
    /** Crée un randonneur avec une adhésion ACTIVE et un nouvel identifiant. */
    fun createHiker(
        email: Email,
        name: PersonName,
        phone: PhoneNumber,
        address: Address,
        dateOfBirth: LocalDate,
        emergencyContact: EmergencyContact,
        skillLevel: SkillLevel,
        waiver: Waiver
    ): Hiker

    fun createLeaderCertification(
        certificateNumber: String,
        issueDate: LocalDate,
        expiryDate: LocalDate,
        organizerLevel: TrailDifficulty
    ): LeaderCertification
}
