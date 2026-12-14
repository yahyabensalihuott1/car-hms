package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.dtos.queries.HikerRegistrationDto
import seg3x02.carhms.application.services.PasswordHasher
import seg3x02.carhms.application.usecases.RegisterHiker
import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.hiker.valueobjects.Address
import seg3x02.carhms.domain.hiker.valueobjects.Email
import seg3x02.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3x02.carhms.domain.hiker.valueobjects.PersonName
import seg3x02.carhms.domain.hiker.valueobjects.PhoneNumber
import seg3x02.carhms.domain.identity.facade.IdentityFacade
import seg3x02.carhms.domain.identity.valueobjects.PasswordHash
import seg3x02.carhms.domain.identity.valueobjects.Role
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class RegisterHikerImpl(
    private val hikerFacade: HikerFacade,
    private val identityFacade: IdentityFacade,
    private val passwordHasher: PasswordHasher,
    private val clock: Clock
) : RegisterHiker {

    override fun registerHiker(registration: HikerRegistrationDto): UUID? = attempt {
        val now = LocalDateTime.now(clock)
        require(registration.password.length >= MIN_PASSWORD_LENGTH) { "Mot de passe trop court" }
        val hikerId = hikerFacade.registerHiker(
            invitationCode = registration.invitationCode,
            email = Email(registration.email.trim().lowercase()),
            name = PersonName(registration.firstName, registration.lastName),
            phone = PhoneNumber(registration.phone),
            address = with(registration.address) { Address(street, city, province, postalCode) },
            dateOfBirth = registration.dateOfBirth,
            emergencyContact = EmergencyContact(registration.emergencyContact.name, PhoneNumber(registration.emergencyContact.phone)),
            skillLevel = SkillLevel.valueOf(registration.skillLevel),
            waiverAccepted = registration.waiverAccepted,
            guardianName = registration.guardianName,
            now = now
        )
        identityFacade.createAccount(
            hikerId, registration.email.trim().lowercase(), PasswordHash(passwordHasher.hash(registration.password)), setOf(Role.HIKER), now
        )
        hikerId
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 8
    }
}
