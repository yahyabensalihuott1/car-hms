package seg3x02.carhms.domain.registration.valueobjects

import seg3x02.carhms.domain.common.valueobjects.SkillLevel
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.registration.entities.Registration
import java.util.UUID

enum class RegistrationStatus { CONFIRMED, WAITLISTED, CANCELLED }

/** Ce que le sous-domaine Inscriptions doit savoir du randonneur (traduit depuis le sous-domaine Randonneurs). */
data class ParticipantProfile(val hikerId: UUID, val activeMember: Boolean, val skillLevel: SkillLevel)

/** Ce que le sous-domaine Inscriptions doit savoir de la randonnée (traduit depuis le sous-domaine Randonnées). */
data class HikeOffering(
    val hikeId: UUID,
    val difficulty: TrailDifficulty,
    val capacity: Int,
    val acceptsRegistrationChanges: Boolean,
    val organizerId: UUID? = null
)

data class SignUpOutcome(
    val registration: Registration,
    val waitlistPosition: Int?,
    val hikeBecameFull: Boolean
)

data class CancellationOutcome(
    val cancelled: Registration,
    val promoted: Registration?,
    val spotFreed: Boolean
)
