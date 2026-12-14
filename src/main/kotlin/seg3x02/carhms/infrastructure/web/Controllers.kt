package seg3x02.carhms.infrastructure.web

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.AuthenticationException
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import seg3x02.carhms.application.dtos.queries.CancelSignUpDto
import seg3x02.carhms.application.dtos.queries.HikeCancelDto
import seg3x02.carhms.application.dtos.queries.HikeCreateDto
import seg3x02.carhms.application.dtos.queries.HikeSearchDto
import seg3x02.carhms.application.dtos.queries.HikerAdminUpdateDto
import seg3x02.carhms.application.dtos.queries.HikerProfileUpdateDto
import seg3x02.carhms.application.dtos.queries.HikerRegistrationDto
import seg3x02.carhms.application.dtos.queries.LeaderCertificationCreateDto
import seg3x02.carhms.application.dtos.queries.SignUpDto
import seg3x02.carhms.application.dtos.responses.ScheduledRunDto
import seg3x02.carhms.application.usecases.AuthenticateUser
import seg3x02.carhms.application.usecases.BrowseHikes
import seg3x02.carhms.application.usecases.BrowseTrails
import seg3x02.carhms.application.usecases.CancelHike
import seg3x02.carhms.application.usecases.CancelSignUp
import seg3x02.carhms.application.usecases.CloseHike
import seg3x02.carhms.application.usecases.ConsultHikers
import seg3x02.carhms.application.usecases.CreateHike
import seg3x02.carhms.application.usecases.GenerateTrailUsageReport
import seg3x02.carhms.application.usecases.ManageInvitationCodes
import seg3x02.carhms.application.usecases.RegisterHiker
import seg3x02.carhms.application.usecases.RunScheduledTasks
import seg3x02.carhms.application.usecases.SendHikeReminder
import seg3x02.carhms.application.usecases.SignUpForHike
import seg3x02.carhms.application.usecases.SynchronizeTrails
import seg3x02.carhms.application.usecases.UpdateHiker
import seg3x02.carhms.infrastructure.security.CarHmsUser
import java.time.LocalDate
import java.util.UUID

/*
 * Adaptateurs Web (API REST). Les contrôleurs traduisent HTTP ↔ DTO et appellent
 * uniquement les commandes de la couche application ; ils n'accèdent jamais aux dépôts
 * ni au domaine. L'identifiant de l'utilisateur provient toujours de la session.
 */

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authenticationManager: AuthenticationManager,
    private val securityContextRepository: SecurityContextRepository,
    private val authenticateUser: AuthenticateUser
) {
    /** Se connecter. */
    @PostMapping("/login")
    fun login(@RequestBody body: LoginRequest, request: HttpServletRequest, response: HttpServletResponse): ResponseEntity<Any> {
        val authentication = try {
            authenticationManager.authenticate(UsernamePasswordAuthenticationToken(body.email.trim(), body.password))
        } catch (e: AuthenticationException) {
            // 2a : ne pas préciser lequel des deux identifiants est erroné.
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiError("Courriel ou mot de passe invalide"))
        }
        request.getSession(false)?.let { request.changeSessionId() } // protection contre la fixation de session
        val context = SecurityContextHolder.createEmptyContext().apply { this.authentication = authentication }
        SecurityContextHolder.setContext(context)
        securityContextRepository.saveContext(context, request, response)
        val user = authentication.principal as CarHmsUser
        return ResponseEntity.ok(authenticateUser.getSession(user.userId))
    }

    /** Session courante (204 si visiteur). Se déconnecter : POST /api/auth/logout (Spring Security). */
    @GetMapping("/session")
    fun session(@AuthenticationPrincipal user: CarHmsUser?): ResponseEntity<Any> =
        user?.let { authenticateUser.getSession(it.userId) }?.let { ResponseEntity.ok<Any>(it) }
            ?: ResponseEntity.noContent().build()
}

@RestController
@RequestMapping("/api/hikes")
class HikeController(
    private val browseHikes: BrowseHikes,
    private val createHike: CreateHike,
    private val cancelHike: CancelHike,
    private val signUpForHike: SignUpForHike,
    private val consultHikers: ConsultHikers
) {
    /** Parcourir les randonnées (public) avec filtres facultatifs. */
    @GetMapping
    fun list(
        @RequestParam(required = false) trailName: String?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) difficulty: String?
    ) = if (trailName.isNullOrBlank() && date == null && difficulty.isNullOrBlank()) browseHikes.listOpenHikes()
    else browseHikes.searchHikes(HikeSearchDto(trailName, date, difficulty))

    @GetMapping("/{id}")
    fun details(@PathVariable id: UUID, @AuthenticationPrincipal user: CarHmsUser?): ResponseEntity<Any> =
        browseHikes.getHikeDetails(id, user?.userId)?.let { ResponseEntity.ok<Any>(it) } ?: notFound()

    /** Créer une randonnée (organisateur). */
    @PostMapping
    fun create(@RequestBody body: HikeCreateRequest, @AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> {
        val id = createHike.createHike(
            HikeCreateDto(
                user.userId, body.trailId, body.title, body.description, body.startDateTime,
                body.expectedDurationMinutes, body.registrationDeadline, body.capacity,
                body.meetingPointLatitude, body.meetingPointLongitude
            )
        ) ?: return refused("Création refusée")
        return ResponseEntity.status(HttpStatus.CREATED).body(IdResponse(id))
    }

    /** Annuler une randonnée (son organisateur ou un administrateur). */
    @PostMapping("/{id}/cancel")
    fun cancel(@PathVariable id: UUID, @RequestBody body: CancelHikeRequest, @AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> =
        if (cancelHike.cancelHike(HikeCancelDto(user.userId, id, body.reason))) ResponseEntity.noContent().build()
        else refused("Annulation refusée")

    /** S'inscrire à une randonnée (randonneur). */
    @PostMapping("/{id}/registrations")
    fun signUp(@PathVariable id: UUID, @AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> {
        val registrationId = signUpForHike.signUpForHike(SignUpDto(user.userId, id)) ?: return refused("Inscription refusée")
        return ResponseEntity.status(HttpStatus.CREATED).body(IdResponse(registrationId))
    }

    /** Participants (organisateur de la randonnée ou administrateur : confidentialité). */
    @GetMapping("/{id}/participants")
    fun participants(@PathVariable id: UUID, @AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> =
        consultHikers.listParticipants(user.userId, id)?.let { ResponseEntity.ok<Any>(it) } ?: forbidden()
}

@RestController
@RequestMapping("/api/me")
class MyAccountController(
    private val consultHikers: ConsultHikers,
    private val updateHiker: UpdateHiker,
    private val cancelSignUp: CancelSignUp,
    private val browseHikes: BrowseHikes
) {
    @GetMapping("/profile")
    fun profile(@AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> =
        consultHikers.getHikerProfile(user.userId, user.userId)?.let { ResponseEntity.ok<Any>(it) } ?: notFound()

    /** Mettre à jour son profil. */
    @PutMapping("/profile")
    fun updateProfile(@RequestBody body: ProfileUpdateRequest, @AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> {
        val ok = updateHiker.updateHikerProfile(
            HikerProfileUpdateDto(
                user.userId, user.userId, body.firstName, body.lastName, body.phone, body.address,
                body.emergencyContact, body.newPassword?.takeIf { it.isNotBlank() }
            )
        )
        return if (ok) ResponseEntity.noContent().build() else refused("Mise à jour refusée")
    }

    @GetMapping("/registrations")
    fun registrations(@AuthenticationPrincipal user: CarHmsUser) = consultHikers.listRegistrations(user.userId)

    /** Annuler une inscription. */
    @DeleteMapping("/registrations/{id}")
    fun cancelRegistration(@PathVariable id: UUID, @AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> =
        if (cancelSignUp.cancelSignUp(CancelSignUpDto(user.userId, id))) ResponseEntity.noContent().build()
        else refused("Annulation refusée")

    /** Randonnées accessibles à son niveau (Parcourir les randonnées, 2a). */
    @GetMapping("/hikes-for-my-level")
    fun hikesForMyLevel(@AuthenticationPrincipal user: CarHmsUser) = browseHikes.listHikesForHiker(user.userId)
}

@RestController
@RequestMapping("/api/hikers")
class HikerRegistrationController(private val registerHiker: RegisterHiker) {
    /** Enregistrer un randonneur avec un code d'invitation (visiteur). */
    @PostMapping("/register")
    fun register(@RequestBody body: HikerRegistrationDto): ResponseEntity<Any> {
        val id = registerHiker.registerHiker(body) ?: return refused("Enregistrement refusé")
        return ResponseEntity.status(HttpStatus.CREATED).body(IdResponse(id))
    }
}

@RestController
class CatalogController(private val browseTrails: BrowseTrails, private val browseHikes: BrowseHikes) {
    /** Sentiers de la copie locale du catalogue de la CCN. */
    @GetMapping("/api/trails")
    fun trails() = browseTrails.listTrails()

    /** Randonnées de l'organisateur connecté, tous statuts. */
    @GetMapping("/api/organizer/hikes")
    fun myOrganizedHikes(@AuthenticationPrincipal user: CarHmsUser) = browseHikes.listHikesOrganizedBy(user.userId)
}

@RestController
@RequestMapping("/api/admin")
class AdminController(
    private val consultHikers: ConsultHikers,
    private val updateHiker: UpdateHiker,
    private val generateTrailUsageReport: GenerateTrailUsageReport,
    private val runScheduledTasks: RunScheduledTasks,
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
    private val manageInvitationCodes: ManageInvitationCodes,
    private val synchronizeTrails: SynchronizeTrails
) {
    @GetMapping("/hikers")
    fun hikers(@AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> =
        consultHikers.listHikers(user.userId)?.let { ResponseEntity.ok<Any>(it) } ?: forbidden()

    @GetMapping("/hikers/{id}")
    fun hiker(@PathVariable id: UUID, @AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> =
        consultHikers.getHikerProfile(user.userId, id)?.let { ResponseEntity.ok<Any>(it) } ?: notFound()

    /** Mettre à jour le statut d'adhésion ou le niveau d'un randonneur. */
    @PutMapping("/hikers/{id}")
    fun updateHiker(@PathVariable id: UUID, @RequestBody body: AdminHikerUpdateRequest, @AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> =
        if (updateHiker.updateHikerAdministrativeInfo(
                HikerAdminUpdateDto(user.userId, id, body.membershipStatus?.takeIf { it.isNotBlank() }, body.skillLevel?.takeIf { it.isNotBlank() })
            )
        ) ResponseEntity.noContent().build() else refused("Mise à jour refusée")

    /** Enregistrer une certification de chef de randonnée. */
    @PostMapping("/hikers/{id}/certification")
    fun certify(@PathVariable id: UUID, @RequestBody body: CertificationRequest, @AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> =
        if (updateHiker.recordLeaderCertification(
                LeaderCertificationCreateDto(user.userId, id, body.certificateNumber, body.issueDate, body.expiryDate, body.organizerLevel)
            )
        ) ResponseEntity.noContent().build() else refused("Certification refusée")

    /** Générer un rapport d'utilisation des sentiers. */
    @GetMapping("/reports/trail-usage")
    fun report(
        @RequestParam(required = false) trailId: UUID?,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate,
        @AuthenticationPrincipal user: CarHmsUser
    ): ResponseEntity<Any> =
        generateTrailUsageReport.generateTrailUsageReport(user.userId, trailId, from, to)?.let { ResponseEntity.ok<Any>(it) }
            ?: refused("Période invalide")

    // ---- Déclenchement manuel des tâches du planificateur (tests et démonstration) ----

    @PostMapping("/scheduler/close-due-hikes")
    fun closeDue() = ScheduledRunDto("closeDueHikes", runScheduledTasks.closeDueHikes())

    @PostMapping("/scheduler/send-due-reminders")
    fun remindDue() = ScheduledRunDto("sendDueReminders", runScheduledTasks.sendDueReminders())

    @PostMapping("/scheduler/retry-emails")
    fun retryEmails() = ScheduledRunDto("retryUnsentNotifications", runScheduledTasks.retryUnsentNotifications())

    @PostMapping("/scheduler/synchronize-trails")
    fun syncTrails() = ScheduledRunDto("synchronizeTrails", synchronizeTrails.synchronizeTrails())

    /** Fermer une randonnée précise (la date limite doit être atteinte). */
    @PostMapping("/hikes/{id}/close")
    fun close(@PathVariable id: UUID): ResponseEntity<Any> =
        if (closeHike.closeHike(id)) ResponseEntity.noContent().build() else refused("Fermeture refusée")

    /** Envoyer le rappel d'une randonnée précise maintenant (sans attendre la veille à 8 h). */
    @PostMapping("/hikes/{id}/send-reminders")
    fun remind(@PathVariable id: UUID): ResponseEntity<Any> =
        if (sendHikeReminder.sendHikeReminders(id)) ResponseEntity.noContent().build() else refused("Rappel refusé")

    @GetMapping("/invitation-codes")
    fun codes(@AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> =
        manageInvitationCodes.listInvitationCodes(user.userId)?.let { ResponseEntity.ok<Any>(it) } ?: forbidden()

    @PostMapping("/invitation-codes")
    fun issueCode(@RequestBody body: InvitationCodeRequest, @AuthenticationPrincipal user: CarHmsUser): ResponseEntity<Any> =
        manageInvitationCodes.issueInvitationCode(user.userId, body.code)?.let { ResponseEntity.status(HttpStatus.CREATED).body<Any>(mapOf("code" to it)) }
            ?: refused("Code refusé")
}
