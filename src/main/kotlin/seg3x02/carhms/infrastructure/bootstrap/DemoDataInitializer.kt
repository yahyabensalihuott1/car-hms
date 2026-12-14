package seg3x02.carhms.infrastructure.bootstrap

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import seg3x02.carhms.application.dtos.queries.AddressCreateDto
import seg3x02.carhms.application.dtos.queries.EmergencyContactCreateDto
import seg3x02.carhms.application.dtos.queries.HikeCreateDto
import seg3x02.carhms.application.dtos.queries.HikerRegistrationDto
import seg3x02.carhms.application.dtos.queries.LeaderCertificationCreateDto
import seg3x02.carhms.application.dtos.queries.SignUpDto
import seg3x02.carhms.application.dtos.responses.TrailDto
import seg3x02.carhms.application.services.PasswordHasher
import seg3x02.carhms.application.usecases.AuthenticateUser
import seg3x02.carhms.application.usecases.BrowseTrails
import seg3x02.carhms.application.usecases.CreateHike
import seg3x02.carhms.application.usecases.ManageInvitationCodes
import seg3x02.carhms.application.usecases.RegisterHiker
import seg3x02.carhms.application.usecases.SignUpForHike
import seg3x02.carhms.application.usecases.SynchronizeTrails
import seg3x02.carhms.application.usecases.UpdateHiker
import seg3x02.carhms.domain.identity.facade.IdentityFacade
import seg3x02.carhms.domain.identity.valueobjects.PasswordHash
import seg3x02.carhms.domain.identity.valueobjects.Role
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.util.UUID

/**
 * Données initiales (installation) : charge les sentiers de la CCN, crée le compte
 * administrateur (H2), des codes d'invitation (H4) et des données de démonstration.
 * Tout passe par les commandes de la couche application, sauf le compte administrateur,
 * qui n'a pas de cas d'utilisation (H2) et est créé par la façade Identité.
 */
@Component
class DemoDataInitializer(
    private val synchronizeTrails: SynchronizeTrails,
    private val browseTrails: BrowseTrails,
    private val authenticateUser: AuthenticateUser,
    private val identityFacade: IdentityFacade,
    private val passwordHasher: PasswordHasher,
    private val manageInvitationCodes: ManageInvitationCodes,
    private val registerHiker: RegisterHiker,
    private val updateHiker: UpdateHiker,
    private val createHike: CreateHike,
    private val signUpForHike: SignUpForHike,
    private val clock: Clock,
    @Value("\${carhms.demo-data:true}") private val demoData: Boolean
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @EventListener(ApplicationReadyEvent::class)
    fun initialize() {
        val trails = synchronizeTrails.synchronizeTrails()
        log.info("Catalogue des sentiers : {} sentier(s) chargé(s) depuis la CCN", trails)
        if (authenticateUser.findCredentials(ADMIN_EMAIL) != null) return

        val now = LocalDateTime.now(clock)
        val adminId = UUID.randomUUID()
        identityFacade.createAccount(adminId, ADMIN_EMAIL, PasswordHash(passwordHasher.hash(ADMIN_PASSWORD)), setOf(Role.ADMINISTRATOR), now)
        (1..10).forEach { manageInvitationCodes.issueInvitationCode(adminId, "CAIRN-2026-%04d".format(it)) }
        log.info("Compte administrateur et codes d'invitation créés")
        if (demoData) seedDemo(adminId, now)
    }

    private fun seedDemo(adminId: UUID, now: LocalDateTime) {
        val omar = register("CAIRN-2026-0001", "organisateur@cairn.ca", "Organisateur2026!", "Omar", "Haddad", "EXPERT")
        val lea = register("CAIRN-2026-0002", "randonneur@cairn.ca", "Randonneur2026!", "Léa", "Tremblay", "INTERMEDIATE")
        val sam = register("CAIRN-2026-0003", "sam@cairn.ca", "Randonneur2026!", "Sam", "Gagnon", "ADVANCED")
        register("CAIRN-2026-0004", "zoe@cairn.ca", "Randonneur2026!", "Zoé", "Roy", "ADVANCED")
        if (omar == null || lea == null || sam == null) return

        updateHiker.recordLeaderCertification(
            LeaderCertificationCreateDto(adminId, omar, "CHR-2026-001", now.toLocalDate().minusYears(1), now.toLocalDate().plusYears(2), "VERY_DIFFICULT")
        )

        val today = now.toLocalDate()
        val tomorrow = today.plusDays(1).atTime(9, 0)
        hike(omar, "Sortie de demain matin", tomorrow, tomorrow.minusHours(2), 10, listOf("Lauriault", "Lac-des-Fées", "Pionniers"))
            ?.let { id -> listOf(lea, sam).forEach { signUpForHike.signUpForHike(SignUpDto(it, id)) } }

        val inAWeek = today.plusDays(7).atTime(8, 30)
        hike(omar, "Petit groupe aux chutes", inAWeek, inAWeek.minusDays(2), 2, listOf("Huron", "La chute de Luskville", "Lusk"))
            ?.let { id -> listOf(lea, sam).forEach { signUpForHike.signUpForHike(SignUpDto(it, id)) } }

        val inTwoWeeks = today.plusDays(14).atTime(9, 30)
        hike(omar, "Grande boucle des crêtes", inTwoWeeks, inTwoWeeks.minusDays(3), 12, listOf("Western", "Mont King", "Lusk"), meetingOffset = true)

        val inThreeDays = today.plusDays(3).atTime(10, 0)
        hike(omar, "Inscriptions bientôt fermées", inThreeDays, now.plusMinutes(5), 8, listOf("Pionniers", "Camp Fortune", "Cascade"))
        log.info("Données de démonstration créées")
    }

    private fun register(code: String, email: String, password: String, first: String, last: String, level: String): UUID? =
        registerHiker.registerHiker(
            HikerRegistrationDto(
                invitationCode = code, email = email, password = password, firstName = first, lastName = last,
                phone = "613-555-01" + (10..99).random(),
                address = AddressCreateDto("100 rue Principale", "Gatineau", "QC", "J8X 1A1"),
                dateOfBirth = LocalDate.of(1994, 5, 12),
                emergencyContact = EmergencyContactCreateDto("Personne-ressource de $first", "819-555-0199"),
                skillLevel = level, waiverAccepted = true
            )
        )

    private fun hike(
        organizer: UUID, title: String, start: LocalDateTime, deadline: LocalDateTime, capacity: Int,
        preferredTrails: List<String>, meetingOffset: Boolean = false
    ): UUID? {
        val trail = chooseTrail(start.toLocalDate(), preferredTrails) ?: return null
        val meeting = if (meetingOffset) trail.start.latitude + 0.002 to trail.start.longitude + 0.002 else null
        return createHike.createHike(
            HikeCreateDto(
                organizer, trail.trailId, title,
                "Randonnée de démonstration sur le sentier ${trail.name}. Apportez de l'eau et des vêtements adaptés à la météo.",
                start, 180, deadline, capacity, meeting?.first, meeting?.second
            )
        )
    }

    /** Un sentier où la randonnée est permise et en saison à cette date, de préférence parmi les noms donnés. */
    private fun chooseTrail(date: LocalDate, preferred: List<String>): TrailDto? {
        val open = browseTrails.listTrails().filter { it.hikingAllowed && inSeason(it.season, date.month) }
        return preferred.firstNotNullOfOrNull { name -> open.firstOrNull { it.name.equals(name, ignoreCase = true) } }
            ?: open.firstOrNull { it.difficulty == "EASY" } ?: open.firstOrNull()
    }

    private fun inSeason(season: String, month: Month) = when (season) {
        "SUMMER" -> month.value in 5..10
        "WINTER" -> month.value >= 11 || month.value <= 4
        else -> true
    }

    companion object {
        const val ADMIN_EMAIL = "admin@cairn.ca"
        const val ADMIN_PASSWORD = "Admin2026!"
    }
}
