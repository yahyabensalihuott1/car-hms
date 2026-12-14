package seg3x02.carhms.application.dtos.responses

import seg3x02.carhms.application.dtos.queries.AddressCreateDto
import seg3x02.carhms.application.dtos.queries.EmergencyContactCreateDto
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

data class GeoPointDto(val latitude: Double, val longitude: Double)

data class StatusTransitionDto(
    val from: String?,
    val to: String,
    val actorName: String,
    val at: LocalDateTime,
    val reason: String?
)

data class HikeDetailsDto(
    val hikeId: UUID,
    val title: String,
    val description: String,
    val trailId: UUID,
    val trailName: String,
    val difficulty: String,
    val startDateTime: LocalDateTime,
    val expectedDurationMinutes: Int,
    val registrationDeadline: LocalDateTime,
    val capacity: Int,
    val confirmedCount: Int,
    val waitlistCount: Int,
    val remainingSpots: Int,
    val status: String,
    val completed: Boolean,
    val acceptsRegistrations: Boolean,
    val organizerId: UUID,
    val organizerName: String,
    val startingPoint: String,
    val trailStart: GeoPointDto,
    val meetingPoint: GeoPointDto,
    val meetingPointChosen: Boolean,
    val route: List<List<GeoPointDto>>,
    val reminderSent: Boolean,
    /** Historique du cycle de vie, visible seulement par l'organisateur et les administrateurs. */
    val history: List<StatusTransitionDto>
)

data class TrailDto(
    val trailId: UUID,
    val nccId: String,
    val name: String,
    val difficulty: String,
    val season: String,
    val sector: String,
    val hikingAllowed: Boolean,
    val startingPoint: String,
    val start: GeoPointDto,
    val route: List<List<GeoPointDto>>
)

data class CertificationDto(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: String
)

data class HikerProfileDto(
    val hikerId: UUID,
    val email: String,
    val firstName: String,
    val lastName: String,
    val phone: String,
    val address: AddressCreateDto,
    val dateOfBirth: LocalDate,
    val emergencyContact: EmergencyContactCreateDto,
    val skillLevel: String,
    val membershipStatus: String,
    val guardianName: String?,
    val certification: CertificationDto?
)

data class RegistrationDto(
    val registrationId: UUID,
    val hikeId: UUID,
    val hikeTitle: String,
    val trailName: String,
    val hikeStart: LocalDateTime,
    val hikeStatus: String,
    val status: String,
    val waitlistPosition: Int?,
    val registeredAt: LocalDateTime,
    val cancellable: Boolean
)

data class ParticipantDto(
    val registrationId: UUID,
    val hikerId: UUID,
    val name: String,
    val email: String,
    val phone: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val status: String,
    val waitlistPosition: Int?
)

data class TrailUsageReportDto(
    val trailId: UUID,
    val trailName: String,
    val from: LocalDate,
    val to: LocalDate,
    val hikeCount: Int,
    val confirmedParticipants: Int,
    val cancelledHikes: Int
)

data class InvitationCodeDto(val code: String, val used: Boolean, val usedAt: LocalDateTime?)

/** Identifiants d'un compte, pour l'authentification (le hachage ne quitte jamais le backend). */
data class AccountCredentialsDto(
    val userId: UUID,
    val email: String,
    val passwordHash: String,
    val roles: Set<String>
)

data class SessionDto(
    val userId: UUID,
    val email: String,
    val displayName: String,
    val roles: Set<String>,
    val hiker: Boolean
)

data class ScheduledRunDto(val task: String, val processed: Int)
