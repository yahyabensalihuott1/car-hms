package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.dtos.queries.AddressCreateDto
import seg3x02.carhms.application.dtos.queries.EmergencyContactCreateDto
import seg3x02.carhms.application.dtos.responses.AccountCredentialsDto
import seg3x02.carhms.application.dtos.responses.CertificationDto
import seg3x02.carhms.application.dtos.responses.HikerProfileDto
import seg3x02.carhms.application.dtos.responses.InvitationCodeDto
import seg3x02.carhms.application.dtos.responses.ParticipantDto
import seg3x02.carhms.application.dtos.responses.RegistrationDto
import seg3x02.carhms.application.dtos.responses.SessionDto
import seg3x02.carhms.application.dtos.responses.TrailDto
import seg3x02.carhms.application.dtos.responses.TrailUsageReportDto
import seg3x02.carhms.application.usecases.AuthenticateUser
import seg3x02.carhms.application.usecases.BrowseTrails
import seg3x02.carhms.application.usecases.ConsultHikers
import seg3x02.carhms.application.usecases.GenerateTrailUsageReport
import seg3x02.carhms.application.usecases.ManageInvitationCodes
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hike.valueobjects.HikeStatus
import seg3x02.carhms.domain.hiker.entities.Hiker
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.identity.facade.IdentityFacade
import seg3x02.carhms.domain.identity.valueobjects.Role
import seg3x02.carhms.domain.registration.facade.RegistrationFacade
import seg3x02.carhms.domain.reporting.services.TrailUsageReportBuilder
import seg3x02.carhms.domain.reporting.valueobjects.HikeUsageRecord
import seg3x02.carhms.domain.reporting.valueobjects.ReportingPeriod
import seg3x02.carhms.domain.trail.facade.TrailFacade
import seg3x02.carhms.domain.trail.valueobjects.Season
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class AuthenticateUserImpl(
    private val identityFacade: IdentityFacade,
    private val hikerFacade: HikerFacade
) : AuthenticateUser {

    override fun findCredentials(email: String): AccountCredentialsDto? =
        identityFacade.findAccountByEmail(email)?.let {
            AccountCredentialsDto(it.id, it.email, it.passwordHash.value, it.roles.map { r -> r.name }.toSet())
        }

    override fun getSession(userId: UUID): SessionDto? {
        val account = identityFacade.getAccount(userId) ?: return null
        val hiker = hikerFacade.getHiker(userId)
        return SessionDto(
            userId = account.id,
            email = account.email,
            displayName = hiker?.name?.fullName ?: "Administrateur",
            roles = account.roles.map { it.name }.toSet(),
            hiker = hiker != null
        )
    }
}

class BrowseTrailsImpl(private val trailFacade: TrailFacade) : BrowseTrails {
    override fun listTrails(): List<TrailDto> = trailFacade.allTrails().map { trail ->
        TrailDto(
            trailId = trail.id,
            nccId = trail.nccId,
            name = trail.name,
            difficulty = trail.difficulty.name,
            season = seasonName(trail.season),
            sector = trail.sector,
            hikingAllowed = trail.hikingAllowed,
            startingPoint = trail.startingPoint.name,
            start = trail.startingPoint.location.toDto(),
            route = trail.route.map { segment -> segment.map { it.toDto() } }
        )
    }

    private fun seasonName(season: Season) = when (season) {
        Season.SUMMER -> "SUMMER"
        Season.WINTER -> "WINTER"
        Season.ALL_YEAR -> "ALL_YEAR"
        else -> "${season.firstMonth}-${season.lastMonth}"
    }
}

class ConsultHikersImpl(
    private val hikerFacade: HikerFacade,
    private val identityFacade: IdentityFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val clock: Clock
) : ConsultHikers {

    override fun getHikerProfile(requesterId: UUID, hikerId: UUID): HikerProfileDto? {
        if (requesterId != hikerId && !isAdmin(requesterId)) return null
        return hikerFacade.getHiker(hikerId)?.let(::profileOf)
    }

    override fun listHikers(adminId: UUID): List<HikerProfileDto>? =
        if (!isAdmin(adminId)) null else hikerFacade.allHikers().map(::profileOf)

    override fun listRegistrations(hikerId: UUID): List<RegistrationDto> {
        val now = LocalDateTime.now(clock)
        return registrationFacade.registrationsOfHiker(hikerId).mapNotNull { r ->
            val hike = hikeFacade.getHike(r.hikeId) ?: return@mapNotNull null
            RegistrationDto(
                registrationId = r.id,
                hikeId = hike.id,
                hikeTitle = hike.title,
                trailName = hike.trail.name,
                hikeStart = hike.schedule.start,
                hikeStatus = hike.status.name,
                status = r.status.name,
                waitlistPosition = registrationFacade.waitlistPosition(r.id),
                registeredAt = r.registeredAt,
                cancellable = r.isActive && hike.acceptsRegistrationChanges(now)
            )
        }
    }

    override fun listParticipants(requesterId: UUID, hikeId: UUID): List<ParticipantDto>? {
        val hike = hikeFacade.getHike(hikeId) ?: return null
        if (!hike.isOrganizedBy(requesterId) && !isAdmin(requesterId)) return null
        return registrationFacade.activeRegistrations(hikeId).mapNotNull { r ->
            val hiker = hikerFacade.getHiker(r.hikerId) ?: return@mapNotNull null
            ParticipantDto(
                registrationId = r.id,
                hikerId = hiker.id,
                name = hiker.name.fullName,
                email = hiker.email.value,
                phone = hiker.phone.value,
                emergencyContactName = hiker.emergencyContact.name,
                emergencyContactPhone = hiker.emergencyContact.phone.value,
                status = r.status.name,
                waitlistPosition = registrationFacade.waitlistPosition(r.id)
            )
        }
    }

    private fun isAdmin(userId: UUID) = identityFacade.hasRole(userId, Role.ADMINISTRATOR)

    private fun profileOf(hiker: Hiker) = HikerProfileDto(
        hikerId = hiker.id,
        email = hiker.email.value,
        firstName = hiker.name.firstName,
        lastName = hiker.name.lastName,
        phone = hiker.phone.value,
        address = with(hiker.address) { AddressCreateDto(street, city, province, postalCode) },
        dateOfBirth = hiker.dateOfBirth,
        emergencyContact = EmergencyContactCreateDto(hiker.emergencyContact.name, hiker.emergencyContact.phone.value),
        skillLevel = hiker.skillLevel.name,
        membershipStatus = hiker.membershipStatus.name,
        guardianName = hiker.waiver.guardianName,
        certification = hiker.certification?.let {
            CertificationDto(it.certificateNumber, it.issueDate, it.expiryDate, it.organizerLevel.name)
        }
    )
}

class GenerateTrailUsageReportImpl(
    private val identityFacade: IdentityFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val trailFacade: TrailFacade,
    private val builder: TrailUsageReportBuilder = TrailUsageReportBuilder()
) : GenerateTrailUsageReport {

    override fun generateTrailUsageReport(
        adminId: UUID,
        trailId: UUID?,
        from: LocalDate,
        to: LocalDate
    ): List<TrailUsageReportDto>? = attempt {
        if (!identityFacade.hasRole(adminId, Role.ADMINISTRATOR)) refuse("Réservé aux administrateurs")
        val period = ReportingPeriod(from, to)
        val records = hikeFacade.allHikes()
            .filter { trailId == null || it.trail.trailId == trailId }
            .map {
                HikeUsageRecord(
                    trailId = it.trail.trailId,
                    trailName = it.trail.name,
                    date = it.schedule.start.toLocalDate(),
                    cancelled = it.status == HikeStatus.CANCELLED,
                    confirmedParticipants = registrationFacade.countConfirmed(it.id)
                )
            }
        val rows = builder.build(period, records).map {
            TrailUsageReportDto(it.trailId, it.trailName, from, to, it.hikeCount, it.confirmedParticipants, it.cancelledHikes)
        }
        // 4a : un sentier choisi sans randonnée dans la période donne des valeurs nulles.
        if (rows.isEmpty() && trailId != null) {
            val trail = trailFacade.getTrail(trailId) ?: refuse("Sentier inconnu")
            listOf(TrailUsageReportDto(trail.id, trail.name, from, to, 0, 0, 0))
        } else {
            rows
        }
    }
}

class ManageInvitationCodesImpl(
    private val identityFacade: IdentityFacade,
    private val hikerFacade: HikerFacade,
    private val clock: Clock
) : ManageInvitationCodes {

    override fun issueInvitationCode(adminId: UUID, code: String?): String? = attempt {
        if (!identityFacade.hasRole(adminId, Role.ADMINISTRATOR)) refuse("Réservé aux administrateurs")
        val value = code?.trim()?.takeIf { it.isNotEmpty() }?.uppercase()
            ?: "CAIRN-" + UUID.randomUUID().toString().substring(0, 8).uppercase()
        hikerFacade.issueInvitationCode(value, LocalDateTime.now(clock))
        value
    }

    override fun listInvitationCodes(adminId: UUID): List<InvitationCodeDto>? =
        if (!identityFacade.hasRole(adminId, Role.ADMINISTRATOR)) null
        else hikerFacade.invitationCodes().map { InvitationCodeDto(it.code, it.isUsed, it.usedAt) }
}
