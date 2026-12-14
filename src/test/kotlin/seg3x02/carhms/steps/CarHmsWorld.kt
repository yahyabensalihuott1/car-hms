package seg3x02.carhms.steps

import seg3x02.carhms.application.dtos.responses.HikeSummaryDto
import seg3x02.carhms.application.usecases.implementation.BrowseHikesImpl
import seg3x02.carhms.application.usecases.implementation.CancelHikeImpl
import seg3x02.carhms.application.usecases.implementation.CancelSignUpImpl
import seg3x02.carhms.application.usecases.implementation.CloseHikeImpl
import seg3x02.carhms.application.usecases.implementation.CreateHikeImpl
import seg3x02.carhms.application.usecases.implementation.RegisterHikerImpl
import seg3x02.carhms.application.usecases.implementation.SendHikeReminderImpl
import seg3x02.carhms.application.usecases.implementation.SignUpForHikeImpl
import seg3x02.carhms.application.usecases.implementation.UpdateHikerImpl
import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hike.entities.Hike
import seg3x02.carhms.domain.hike.facade.implementation.HikeFacadeImpl
import seg3x02.carhms.domain.hike.valueobjects.Capacity
import seg3x02.carhms.domain.hike.valueobjects.HikeSchedule
import seg3x02.carhms.domain.hike.valueobjects.HikeStatus
import seg3x02.carhms.domain.hike.valueobjects.TrailSnapshot
import seg3x02.carhms.domain.hiker.entities.Hiker
import seg3x02.carhms.domain.hiker.entities.LeaderCertification
import seg3x02.carhms.domain.hiker.facade.implementation.HikerFacadeImpl
import seg3x02.carhms.domain.hiker.valueobjects.Address
import seg3x02.carhms.domain.hiker.valueobjects.Email
import seg3x02.carhms.domain.hiker.valueobjects.EmergencyContact
import seg3x02.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3x02.carhms.domain.hiker.valueobjects.PersonName
import seg3x02.carhms.domain.hiker.valueobjects.PhoneNumber
import seg3x02.carhms.domain.hiker.valueobjects.Waiver
import seg3x02.carhms.domain.identity.facade.implementation.IdentityFacadeImpl
import seg3x02.carhms.domain.identity.valueobjects.PasswordHash
import seg3x02.carhms.domain.identity.valueobjects.Role
import seg3x02.carhms.domain.notification.facade.implementation.NotificationFacadeImpl
import seg3x02.carhms.domain.registration.entities.Registration
import seg3x02.carhms.domain.registration.facade.implementation.RegistrationFacadeImpl
import seg3x02.carhms.domain.registration.valueobjects.RegistrationStatus
import seg3x02.carhms.domain.trail.entities.Trail
import seg3x02.carhms.domain.trail.facade.implementation.TrailFacadeImpl
import seg3x02.carhms.domain.trail.valueobjects.Season
import seg3x02.carhms.domain.trail.valueobjects.StartingPoint
import seg3x02.carhms.stubs.DomainEventEmitterStub
import seg3x02.carhms.stubs.EmailServiceStub
import seg3x02.carhms.stubs.HikeFactoryStub
import seg3x02.carhms.stubs.HikeRepositoryStub
import seg3x02.carhms.stubs.HikerFactoryStub
import seg3x02.carhms.stubs.HikerRepositoryStub
import seg3x02.carhms.stubs.InvitationCodeRepositoryStub
import seg3x02.carhms.stubs.NotificationFactoryStub
import seg3x02.carhms.stubs.NotificationRepositoryStub
import seg3x02.carhms.stubs.PasswordHasherStub
import seg3x02.carhms.stubs.RegistrationFactoryStub
import seg3x02.carhms.stubs.RegistrationRepositoryStub
import seg3x02.carhms.stubs.TestClock
import seg3x02.carhms.stubs.TrailFactoryStub
import seg3x02.carhms.stubs.TrailRepositoryStub
import seg3x02.carhms.stubs.UserAccountFactoryStub
import seg3x02.carhms.stubs.UserAccountRepositoryStub
import seg3x02.carhms.stubs.WeatherServiceStub
import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * État partagé d'un scénario : stubs, façades, cas d'utilisation et noms des objets
 * mentionnés dans les contrats. Une nouvelle instance est créée pour chaque scénario
 * (injection par constructeur via cucumber-picocontainer).
 */
class CarHmsWorld {
    // --- Horloge : aujourd'hui pour les contrats ---
    val clock = TestClock(LocalDateTime.of(2026, 10, 1, 8, 0))
    val now: LocalDateTime get() = clock.now

    // --- Stubs ---
    val events = DomainEventEmitterStub()
    val emailService = EmailServiceStub()
    val weatherService = WeatherServiceStub()
    val passwordHasher = PasswordHasherStub()
    val hikerRepository = HikerRepositoryStub()
    val invitationCodeRepository = InvitationCodeRepositoryStub()
    val trailRepository = TrailRepositoryStub()
    val hikeRepository = HikeRepositoryStub()
    val registrationRepository = RegistrationRepositoryStub()
    val notificationRepository = NotificationRepositoryStub()
    val accountRepository = UserAccountRepositoryStub()
    val hikerFactory = HikerFactoryStub()
    val trailFactory = TrailFactoryStub()
    val hikeFactory = HikeFactoryStub()
    val registrationFactory = RegistrationFactoryStub()
    val accountFactory = UserAccountFactoryStub()

    // --- Façades du domaine ---
    val hikerFacade = HikerFacadeImpl(hikerFactory, hikerRepository, invitationCodeRepository, events)
    val trailFacade = TrailFacadeImpl(trailFactory, trailRepository, events)
    val hikeFacade = HikeFacadeImpl(hikeFactory, hikeRepository, events)
    val registrationFacade = RegistrationFacadeImpl(registrationFactory, registrationRepository, events)
    val notificationFacade = NotificationFacadeImpl(NotificationFactoryStub(), notificationRepository, events)
    val identityFacade = IdentityFacadeImpl(accountFactory, accountRepository, events)

    // --- Cas d'utilisation (couche application) ---
    val browseHikes = BrowseHikesImpl(hikeFacade, hikerFacade, registrationFacade, trailFacade, identityFacade, clock)
    val registerHiker = RegisterHikerImpl(hikerFacade, identityFacade, passwordHasher, clock)
    val signUpForHike = SignUpForHikeImpl(hikerFacade, hikeFacade, registrationFacade, notificationFacade, emailService, clock)
    val cancelSignUp = CancelSignUpImpl(hikerFacade, hikeFacade, registrationFacade, notificationFacade, emailService, clock)
    val updateHiker = UpdateHikerImpl(hikerFacade, identityFacade, passwordHasher, clock)
    val closeHike = CloseHikeImpl(hikeFacade, clock)
    val sendHikeReminder = SendHikeReminderImpl(
        hikerFacade, hikeFacade, registrationFacade, notificationFacade, weatherService, emailService, clock
    )
    val createHike = CreateHikeImpl(hikerFacade, trailFacade, hikeFacade, clock)
    val cancelHike = CancelHikeImpl(hikerFacade, hikeFacade, registrationFacade, identityFacade, notificationFacade, emailService, clock)

    // --- Noms utilisés dans les contrats ---
    val users = mutableMapOf<String, UUID>()
    val hikes = mutableMapOf<String, UUID>()
    val trails = mutableMapOf<String, UUID>()
    var currentHikeName: String? = null
    var lastHikerName: String? = null
    var lastReason: String? = null

    // --- Résultats de la dernière commande ---
    var lastId: UUID? = null
    var lastResult: Boolean? = null
    var lastList: List<HikeSummaryDto> = emptyList()

    private var counter = 0

    // ===================== Fabrication des données de test =====================

    fun emailOf(name: String) = slug(name) + "@example.com"

    fun hiker(name: String): Hiker = hikerRepository.find(userId(name)) ?: error("Randonneur inconnu : $name")

    fun userId(name: String): UUID = users[name] ?: givenHiker(name).id

    fun givenHiker(
        name: String,
        skill: SkillLevel = SkillLevel.ADVANCED,
        status: MembershipStatus = MembershipStatus.ACTIVE,
        phone: String = "613-555-0100",
        dateOfBirth: LocalDate = LocalDate.of(1990, 1, 1)
    ): Hiker {
        users[name]?.let { id -> hikerRepository.find(id)?.let { return it } }
        val hiker = Hiker(
            UUID.randomUUID(), Email(emailOf(name)), PersonName(name, "Test"), PhoneNumber(phone),
            Address("1 rue Principale", "Ottawa", "ON", "K1A 0A1"), dateOfBirth,
            EmergencyContact("Contact Urgence", PhoneNumber("613-555-0999")), skill, status,
            Waiver(now.minusYears(1))
        )
        hikerRepository.save(hiker)
        accountRepository.save(accountFactory.createAccount(hiker.id, hiker.email.value, PasswordHash("hash:x"), setOf(Role.HIKER)))
        users[name] = hiker.id
        return hiker
    }

    fun givenOrganizer(name: String, level: TrailDifficulty = TrailDifficulty.VERY_DIFFICULT, expiry: LocalDate = LocalDate.of(2030, 12, 31)): Hiker {
        val hiker = givenHiker(name)
        giveCertification(hiker, "CERT-${slug(name)}", expiry, level)
        return hiker
    }

    fun giveCertification(hiker: Hiker, number: String, expiry: LocalDate, level: TrailDifficulty) {
        hiker.recordCertification(LeaderCertification(number, LocalDate.of(2025, 1, 1), expiry, level))
        hikerRepository.save(hiker)
        accountRepository.find(hiker.id)?.grant(Role.ORGANIZER)
    }

    fun givenAdmin(name: String): UUID {
        val id = UUID.randomUUID()
        accountRepository.save(accountFactory.createAccount(id, emailOf(name), PasswordHash("hash:x"), setOf(Role.ADMINISTRATOR)))
        users[name] = id
        return id
    }

    fun givenTrail(
        name: String,
        difficulty: TrailDifficulty = TrailDifficulty.MODERATE,
        season: Season = Season.ALL_YEAR,
        hikingAllowed: Boolean = true
    ): Trail {
        trails[name]?.let { id -> trailRepository.find(id)?.let { return it } }
        val trail = trailFactory.createTrail(
            "NCC-${++counter}", name, difficulty, season,
            StartingPoint("Stationnement $name", 45.5, -75.8), "Parc de la Gatineau", hikingAllowed
        )
        trailRepository.save(trail)
        trails[name] = trail.id
        return trail
    }

    fun givenHike(
        title: String,
        trailName: String = title,
        difficulty: TrailDifficulty = TrailDifficulty.MODERATE,
        status: HikeStatus = HikeStatus.OPEN,
        capacity: Int = 10,
        start: LocalDateTime = now.plusDays(7),
        deadline: LocalDateTime = start.minusDays(2),
        organizer: String = "Organisateur"
    ): Hike {
        val trail = givenTrail(trailName, difficulty)
        val organizerId = users[organizer] ?: givenOrganizer(organizer).id
        val hike = Hike(
            UUID.randomUUID(), organizerId, snapshot(trail), title, "Description", HikeSchedule(start, 180, deadline),
            Capacity(capacity), status
        )
        hikeRepository.save(hike)
        hikes[title] = hike.id
        currentHikeName = title
        return hike
    }

    fun snapshot(trail: Trail) = TrailSnapshot(
        trail.id, trail.name, trail.difficulty, trail.startingPoint.name,
        trail.startingPoint.latitude, trail.startingPoint.longitude
    )

    fun hike(title: String): Hike = hikeRepository.find(hikes[title] ?: error("Randonnée inconnue : $title"))!!

    fun currentHike(): Hike = hike(currentHikeName ?: error("Aucune randonnée courante"))

    /** Remplace une randonnée par une copie modifiée (mise en place d'un état de départ). */
    fun replaceHike(
        hike: Hike,
        status: HikeStatus = hike.status,
        schedule: HikeSchedule = hike.schedule
    ): Hike {
        val copy = Hike(
            hike.id, hike.organizerId, hike.trail, hike.title, hike.description, schedule, hike.capacity,
            status, hike.history, hike.reminderSentAt, hike.meetingPoint
        )
        hikeRepository.save(copy)
        return copy
    }

    fun givenRegistration(hikerName: String, hikeTitle: String, status: RegistrationStatus): Registration {
        val hiker = givenHiker(hikerName)
        val registration = Registration(
            UUID.randomUUID(), hiker.id, hikes[hikeTitle]!!, now.minusDays(10).plusMinutes((++counter).toLong()), status
        )
        registrationRepository.save(registration)
        return registration
    }

    fun fillConfirmed(hikeTitle: String, count: Int) {
        repeat(count) { givenRegistration("Participant${++counter}", hikeTitle, RegistrationStatus.CONFIRMED) }
    }

    /** Inscription active (ou la plus récente) d'un randonneur à une randonnée. */
    fun registrationOf(hikerName: String, hikeTitle: String): Registration {
        val all = registrationRepository.findByHike(hikes[hikeTitle]!!).filter { it.hikerId == userId(hikerName) }
        return all.firstOrNull { it.isActive } ?: all.lastOrNull() ?: error("Aucune inscription pour $hikerName")
    }

    private fun slug(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "").lowercase().replace(Regex("[^a-z0-9]+"), ".")
}

/** Traduction des libellés français des contrats vers les valeurs du domaine. */
object Labels {
    fun hikeStatus(s: String) = when (s.trim()) {
        "ouverte" -> HikeStatus.OPEN
        "complète" -> HikeStatus.FULL
        "fermée" -> HikeStatus.CLOSED
        "annulée" -> HikeStatus.CANCELLED
        else -> error("Statut de randonnée inconnu : $s")
    }

    fun registrationStatus(s: String) = when (s.trim()) {
        "confirmée", "confirmées" -> RegistrationStatus.CONFIRMED
        "en liste d'attente" -> RegistrationStatus.WAITLISTED
        "annulée", "annulées" -> RegistrationStatus.CANCELLED
        else -> error("Statut d'inscription inconnu : $s")
    }

    fun membership(s: String) = when (s.trim()) {
        "active" -> MembershipStatus.ACTIVE
        "expirée" -> MembershipStatus.EXPIRED
        "suspendue" -> MembershipStatus.SUSPENDED
        else -> error("Statut d'adhésion inconnu : $s")
    }

    /** Valeur transmise dans un DTO : nom de l'énumération, ou le libellé brut s'il est inconnu. */
    fun membershipCode(s: String) = runCatching { membership(s).name }.getOrDefault(s)

    fun skill(s: String) = when (s.trim()) {
        "débutant" -> SkillLevel.BEGINNER
        "intermédiaire" -> SkillLevel.INTERMEDIATE
        "avancé" -> SkillLevel.ADVANCED
        "expert" -> SkillLevel.EXPERT
        else -> error("Niveau inconnu : $s")
    }

    fun difficulty(s: String) = when (s.trim()) {
        "facile" -> TrailDifficulty.EASY
        "modéré" -> TrailDifficulty.MODERATE
        "difficile" -> TrailDifficulty.DIFFICULT
        "très difficile" -> TrailDifficulty.VERY_DIFFICULT
        else -> error("Difficulté inconnue : $s")
    }

    fun season(s: String) = when (s.trim()) {
        "été" -> Season.SUMMER
        "hiver" -> Season.WINTER
        "toute l'année" -> Season.ALL_YEAR
        else -> error("Saison inconnue : $s")
    }
}
