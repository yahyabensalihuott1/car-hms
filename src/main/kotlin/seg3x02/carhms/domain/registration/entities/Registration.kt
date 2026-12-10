package seg3x02.carhms.domain.registration.entities

import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.registration.valueobjects.RegistrationStatus
import java.time.LocalDateTime
import java.util.UUID

/** Racine de l'agrégat Inscription ; référence le randonneur et la randonnée par leur id. */
class Registration(
    val id: UUID,
    val hikerId: UUID,
    val hikeId: UUID,
    val registeredAt: LocalDateTime,
    status: RegistrationStatus,
    cancelledAt: LocalDateTime? = null
) {
    var status = status; private set
    var cancelledAt = cancelledAt; private set

    val isActive: Boolean get() = status != RegistrationStatus.CANCELLED

    fun belongsTo(hikerId: UUID): Boolean = this.hikerId == hikerId

    fun promote() {
        if (status != RegistrationStatus.WAITLISTED) throw BusinessRuleException("Seule une inscription en attente est promue")
        status = RegistrationStatus.CONFIRMED
    }

    fun cancel(now: LocalDateTime) {
        if (!isActive) throw BusinessRuleException("Inscription déjà annulée")
        status = RegistrationStatus.CANCELLED
        cancelledAt = now
    }
}
