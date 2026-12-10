package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.dtos.queries.HikerAdminUpdateDto
import seg3x02.carhms.application.dtos.queries.HikerProfileUpdateDto
import seg3x02.carhms.application.dtos.queries.LeaderCertificationCreateDto
import seg3x02.carhms.application.services.PasswordHasher
import seg3x02.carhms.application.usecases.UpdateHiker
import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.hiker.valueobjects.Address
import seg3x02.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3x02.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3x02.carhms.domain.hiker.valueobjects.PersonName
import seg3x02.carhms.domain.hiker.valueobjects.PhoneNumber
import seg3x02.carhms.domain.identity.facade.IdentityFacade
import seg3x02.carhms.domain.identity.valueobjects.PasswordHash
import seg3x02.carhms.domain.identity.valueobjects.Role
import java.time.Clock
import java.time.LocalDateTime

class UpdateHikerImpl(
    private val hikerFacade: HikerFacade,
    private val identityFacade: IdentityFacade,
    private val passwordHasher: PasswordHasher,
    private val clock: Clock
) : UpdateHiker {

    override fun updateHikerProfile(update: HikerProfileUpdateDto): Boolean = attempt {
        val now = LocalDateTime.now(clock)
        if (update.requesterId != update.hikerId) refuse("Un randonneur ne modifie que son propre profil")
        hikerFacade.updateProfile(
            hikerId = update.hikerId,
            name = PersonName(update.firstName, update.lastName),
            phone = PhoneNumber(update.phone),
            address = with(update.address) { Address(street, city, province, postalCode) },
            emergencyContact = EmergencyContact(update.emergencyContact.name, PhoneNumber(update.emergencyContact.phone)),
            now = now
        )
        update.newPassword?.let {
            require(it.length >= RegisterHikerImpl.MIN_PASSWORD_LENGTH) { "Mot de passe trop court" }
            identityFacade.changePassword(update.hikerId, PasswordHash(passwordHasher.hash(it)), now)
        }
        true
    } ?: false

    override fun updateHikerAdministrativeInfo(update: HikerAdminUpdateDto): Boolean = attempt {
        val now = LocalDateTime.now(clock)
        if (!identityFacade.hasRole(update.adminId, Role.ADMINISTRATOR)) refuse("Réservé aux administrateurs")
        // Valider toute la demande avant de modifier quoi que ce soit.
        val status = update.membershipStatus?.let { MembershipStatus.valueOf(it) }
        val level = update.skillLevel?.let { SkillLevel.valueOf(it) }
        if (status == null && level == null) refuse("Aucune modification demandée")
        hikerFacade.getHiker(update.hikerId) ?: refuse("Randonneur inconnu")

        status?.let { hikerFacade.changeMembershipStatus(update.hikerId, it, now) }
        level?.let { hikerFacade.changeSkillLevel(update.hikerId, it, now) }
        true
    } ?: false

    override fun recordLeaderCertification(certification: LeaderCertificationCreateDto): Boolean = attempt {
        val now = LocalDateTime.now(clock)
        if (!identityFacade.hasRole(certification.adminId, Role.ADMINISTRATOR)) refuse("Réservé aux administrateurs")
        hikerFacade.recordLeaderCertification(
            hikerId = certification.hikerId,
            certificateNumber = certification.certificateNumber,
            issueDate = certification.issueDate,
            expiryDate = certification.expiryDate,
            organizerLevel = TrailDifficulty.valueOf(certification.organizerLevel),
            now = now
        )
        identityFacade.grantRole(certification.hikerId, Role.ORGANIZER, now)
        true
    } ?: false
}
