package seg3x02.carhms.application.dtos.queries

import java.time.LocalDateTime
import java.util.UUID

data class HikeCreateDto(
    val organizerId: UUID,
    val trailId: UUID,
    val title: String,
    val description: String,
    val startDateTime: LocalDateTime,
    val expectedDurationMinutes: Int,
    val registrationDeadline: LocalDateTime,
    val capacity: Int,
    /** Point de rencontre choisi sur la carte (bonus) ; nul = point de départ du sentier. */
    val meetingPointLatitude: Double? = null,
    val meetingPointLongitude: Double? = null
)
