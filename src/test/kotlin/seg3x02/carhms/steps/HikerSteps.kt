package seg3x02.carhms.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Soit
import seg3x02.carhms.application.dtos.queries.AddressCreateDto
import seg3x02.carhms.application.dtos.queries.EmergencyContactCreateDto
import seg3x02.carhms.application.dtos.queries.HikerAdminUpdateDto
import seg3x02.carhms.application.dtos.queries.HikerProfileUpdateDto
import seg3x02.carhms.application.dtos.queries.HikerRegistrationDto
import seg3x02.carhms.application.dtos.queries.LeaderCertificationCreateDto
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hiker.entities.InvitationCode
import seg3x02.carhms.domain.hiker.valueobjects.Email
import seg3x02.carhms.domain.identity.valueobjects.Role
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Contrats : register_hiker, update_hiker_profile, update_hiker_administrative_info,
 * record_leader_certification.
 */
class HikerSteps(private val world: CarHmsWorld) {

    // ===================== Enregistrer un randonneur =====================

    /** Demande d'enregistrement construite par les étapes « Quand » puis soumise à la première vérification. */
    private var pending: HikerRegistrationDto? = null
    private var submitted = false
    private var hikersBefore = 0

    private fun baseRegistration() = HikerRegistrationDto(
        invitationCode = "CAIRN-2026-0042",
        email = "lea@example.com",
        password = "Secret-2026",
        firstName = "Léa",
        lastName = "Roy",
        phone = "613-555-0101",
        address = AddressCreateDto("12 rue Laurier", "Gatineau", "QC", "J8X 1A1"),
        dateOfBirth = LocalDate.of(1995, 4, 12),
        emergencyContact = EmergencyContactCreateDto("Ana Roy", "613-555-0177"),
        skillLevel = "INTERMEDIATE",
        waiverAccepted = true
    )

    private fun prepare(change: (HikerRegistrationDto) -> HikerRegistrationDto) {
        hikersBefore = world.hikerRepository.hikers.size
        pending = change(pending ?: baseRegistration())
    }

    private fun submit() {
        if (!submitted) {
            submitted = true
            world.lastId = world.registerHiker.registerHiker(pending!!)
        }
    }

    @Soit("le code d'invitation {texte} est valide et non utilisé")
    fun validCode(code: String) {
        world.invitationCodeRepository.save(InvitationCode(code))
    }

    @Soit("aucun randonneur n'utilise le courriel {texte}")
    fun emailUnused(email: String) {
        assertNull(world.hikerRepository.findByEmail(Email(email)))
    }

    @Soit("le code {texte} a déjà été utilisé")
    fun codeAlreadyUsed(code: String) {
        world.invitationCodeRepository.find(code)!!.markUsed(UUID.randomUUID(), world.now.minusDays(3))
    }

    @Soit("un randonneur existe avec le courriel {texte}")
    fun hikerWithEmail(email: String) {
        val name = email.substringBefore("@").replaceFirstChar { it.uppercase() }
        world.givenHiker(name)
        val existing = world.hiker(name)
        assertEquals(email, existing.email.value)
    }

    @Quand("un visiteur s'enregistre avec le code {texte}, le courriel {texte}, la date de naissance {date} et le niveau {texte}")
    fun registersWithAll(code: String, email: String, dob: LocalDate, level: String) {
        prepare { it.copy(invitationCode = code, email = email, dateOfBirth = dob, skillLevel = Labels.skill(level).name) }
    }

    @Quand("un visiteur s'enregistre avec le code {texte} et la date de naissance {date}")
    fun registersWithCodeAndBirth(code: String, dob: LocalDate) {
        prepare { it.copy(invitationCode = code, dateOfBirth = dob) }
    }

    @Quand("un visiteur s'enregistre avec la date de naissance {date} sans nom de tuteur")
    fun registersMinorWithoutGuardian(dob: LocalDate) {
        prepare { it.copy(dateOfBirth = dob, guardianName = null) }
    }

    @Quand("un visiteur s'enregistre avec le code {texte}")
    fun registersWithCode(code: String) {
        prepare { it.copy(invitationCode = code) }
    }

    @Quand("un visiteur s'enregistre avec le courriel {texte}")
    fun registersWithEmail(email: String) {
        prepare { it.copy(email = email) }
    }

    @Quand("un visiteur s'enregistre sans accepter la décharge")
    fun registersWithoutWaiver() {
        prepare { it.copy(waiverAccepted = false) }
    }

    @Quand("il accepte la décharge de responsabilité")
    fun acceptsWaiver() {
        prepare { it.copy(waiverAccepted = true) }
    }

    @Quand("la décharge est acceptée par le tuteur légal {texte}")
    fun guardianAccepts(guardian: String) {
        prepare { it.copy(waiverAccepted = true, guardianName = guardian) }
    }

    @Alors("un randonneur est créé avec une adhésion {texte}")
    fun hikerCreated(membership: String) {
        submit()
        assertNotNull(world.lastId)
        val hiker = world.hikerRepository.find(world.lastId!!)!!
        assertEquals(Labels.membership(membership), hiker.membershipStatus)
        assertTrue(world.identityFacade.hasRole(hiker.id, Role.HIKER))
    }

    @Alors("l'acceptation de la décharge est consignée")
    fun waiverRecorded() {
        submit()
        assertEquals(world.now, world.hikerRepository.find(world.lastId!!)!!.waiver.acceptedAt)
    }

    @Alors("le code {texte} est marqué comme utilisé")
    fun codeMarkedUsed(code: String) {
        submit()
        val invitation = world.invitationCodeRepository.find(code)!!
        assertTrue(invitation.isUsed)
        assertEquals(world.lastId, invitation.usedBy)
    }

    @Alors("le nom du tuteur {texte} est consigné")
    fun guardianRecorded(guardian: String) {
        submit()
        assertEquals(guardian, world.hikerRepository.find(world.lastId!!)!!.waiver.guardianName)
    }

    @Alors("l'enregistrement est refusé")
    fun registrationRefused() {
        submit()
        assertNull(world.lastId)
    }

    @Alors("aucun randonneur n'est créé")
    fun noHikerCreated() {
        submit()
        assertEquals(hikersBefore, world.hikerRepository.hikers.size)
    }

    // ===================== Mettre à jour son profil =====================

    @Soit("un randonneur connecté {texte} avec le téléphone {texte}")
    fun loggedHikerWithPhone(name: String, phone: String) {
        world.givenHiker(name, phone = phone)
    }

    private fun profileUpdate(requester: String, target: String, phone: String, contact: EmergencyContactCreateDto? = null): Boolean {
        val hiker = world.hiker(target)
        return world.updateHiker.updateHikerProfile(
            HikerProfileUpdateDto(
                requesterId = world.userId(requester),
                hikerId = hiker.id,
                firstName = hiker.name.firstName,
                lastName = hiker.name.lastName,
                phone = phone,
                address = AddressCreateDto(hiker.address.street, hiker.address.city, hiker.address.province, hiker.address.postalCode),
                emergencyContact = contact ?: EmergencyContactCreateDto(hiker.emergencyContact.name, hiker.emergencyContact.phone.value)
            )
        )
    }

    @Quand("{texte} change son téléphone pour {texte} et sa personne-ressource pour {texte}")
    fun changesPhoneAndContact(name: String, phone: String, contact: String) {
        world.lastHikerName = name
        val (contactName, contactPhone) = contact.split(",").map { it.trim() }
        world.lastResult = profileUpdate(name, name, phone, EmergencyContactCreateDto(contactName, contactPhone))
    }

    @Quand("{texte} change son téléphone pour {texte}")
    fun changesPhone(name: String, phone: String) {
        world.lastHikerName = name
        world.lastResult = profileUpdate(name, name, phone)
    }

    @Quand("{texte} tente de modifier le profil de {texte}")
    fun triesToEditOther(name: String, other: String) {
        world.givenHiker(other)
        world.lastResult = profileUpdate(name, other, "819-555-0000")
    }

    @Alors("le profil de {texte} contient le téléphone {texte}")
    fun profileHasPhone(name: String, phone: String) {
        assertEquals(true, world.lastResult)
        assertEquals(phone, world.hiker(name).phone.value)
    }

    @Alors("la personne-ressource {texte}")
    fun profileHasContact(contact: String) {
        val c = world.hiker(world.lastHikerName!!).emergencyContact
        assertEquals(contact, "${c.name}, ${c.phone.value}")
    }

    @Alors("le téléphone de {texte} reste {texte}")
    fun phoneUnchanged(name: String, phone: String) {
        assertEquals(phone, world.hiker(name).phone.value)
    }

    // ===================== Informations administratives =====================

    @Soit("un randonneur {texte} avec une adhésion {texte} et le niveau {texte}")
    fun hikerWithMembershipAndLevel(name: String, membership: String, level: String) {
        world.givenHiker(name, skill = Labels.skill(level), status = Labels.membership(membership))
    }

    @Quand("l'administrateur met le statut d'adhésion de {texte} à {texte}")
    fun adminSetsMembership(name: String, status: String) {
        world.lastResult = world.updateHiker.updateHikerAdministrativeInfo(
            HikerAdminUpdateDto(world.userId("Administrateur"), world.userId(name), membershipStatus = Labels.membershipCode(status))
        )
    }

    @Quand("l'administrateur met le niveau de {texte} à {texte}")
    fun adminSetsLevel(name: String, level: String) {
        world.lastResult = world.updateHiker.updateHikerAdministrativeInfo(
            HikerAdminUpdateDto(world.userId("Administrateur"), world.userId(name), skillLevel = Labels.skill(level).name)
        )
    }

    @Quand("{texte} tente de mettre son niveau à {texte}")
    fun hikerTriesToSetOwnLevel(name: String, level: String) {
        world.lastResult = world.updateHiker.updateHikerAdministrativeInfo(
            HikerAdminUpdateDto(world.userId(name), world.userId(name), skillLevel = Labels.skill(level).name)
        )
    }

    @Alors("l'adhésion de {texte} est {texte}")
    fun membershipIs(name: String, status: String) {
        assertEquals(true, world.lastResult)
        assertEquals(Labels.membership(status), world.hiker(name).membershipStatus)
    }

    @Alors("le niveau de {texte} est {texte}")
    fun levelIs(name: String, level: String) {
        assertEquals(true, world.lastResult)
        assertEquals(Labels.skill(level), world.hiker(name).skillLevel)
    }

    // ===================== Certification de chef de randonnée =====================

    @Soit("un randonneur {texte} avec une adhésion {texte}")
    fun hikerWithMembership(name: String, membership: String) {
        world.givenHiker(name, status = Labels.membership(membership))
    }

    @Soit("le certificat {texte} appartient déjà à {texte}")
    fun certificateBelongsTo(number: String, owner: String) {
        world.giveCertification(world.givenHiker(owner), number, LocalDate.of(2028, 1, 1), TrailDifficulty.MODERATE)
    }

    private fun record(admin: String, hiker: String, number: String, issue: LocalDate, expiry: LocalDate, level: TrailDifficulty) {
        world.lastResult = world.updateHiker.recordLeaderCertification(
            LeaderCertificationCreateDto(world.userId(admin), world.userId(hiker), number, issue, expiry, level.name)
        )
    }

    @Quand("l'administrateur enregistre pour {texte} le certificat {texte}, délivré le {date}, expirant le {date}, avec le niveau d'organisateur {texte}")
    fun adminRecordsCertificate(hiker: String, number: String, issue: LocalDate, expiry: LocalDate, level: String) {
        record("Administrateur", hiker, number, issue, expiry, Labels.difficulty(level))
    }

    @Quand("l'administrateur enregistre pour {texte} un certificat délivré le {date} et expirant le {date}")
    fun adminRecordsDates(hiker: String, issue: LocalDate, expiry: LocalDate) {
        record("Administrateur", hiker, "CHR-999", issue, expiry, TrailDifficulty.DIFFICULT)
    }

    @Quand("l'administrateur enregistre pour {texte} le certificat {texte}")
    fun adminRecordsNumber(hiker: String, number: String) {
        record("Administrateur", hiker, number, LocalDate.of(2026, 3, 1), LocalDate.of(2028, 3, 1), TrailDifficulty.DIFFICULT)
    }

    @Quand("{texte} tente d'enregistrer sa propre certification")
    fun hikerRecordsOwnCertificate(name: String) {
        record(name, name, "CHR-500", LocalDate.of(2026, 3, 1), LocalDate.of(2028, 3, 1), TrailDifficulty.DIFFICULT)
    }

    @Alors("{texte} est un organisateur de randonnée de niveau {texte}")
    fun isOrganizer(name: String, level: String) {
        assertEquals(true, world.lastResult)
        val hiker = world.hiker(name)
        assertEquals(Labels.difficulty(level), hiker.certification?.organizerLevel)
        assertTrue(world.identityFacade.hasRole(hiker.id, Role.ORGANIZER))
    }

    @Alors("l'enregistrement de la certification est refusé")
    fun certificationRefused() {
        assertEquals(false, world.lastResult)
    }
}
