package seg3x02.carhms.domain.hike.entities

import seg3x02.carhms.domain.common.valueobjects.Actor
import seg3x02.carhms.domain.common.valueobjects.BusinessRuleException
import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.hike.valueobjects.Capacity
import seg3x02.carhms.domain.hike.valueobjects.HikeSchedule
import seg3x02.carhms.domain.hike.valueobjects.HikeStatus
import seg3x02.carhms.domain.hike.valueobjects.StatusTransition
import seg3x02.carhms.domain.hike.valueobjects.TrailSnapshot
import java.time.LocalDateTime
import java.util.UUID

/** Racine de l'agrégat Randonnée. */
class Hike(
    val id: UUID,
    val organizerId: UUID,
    val trail: TrailSnapshot,
    val title: String,
    val description: String,
    val schedule: HikeSchedule,
    val capacity: Capacity,
    status: HikeStatus,
    history: List<StatusTransition> = emptyList(),
    reminderSentAt: LocalDateTime? = null,
    val meetingPoint: GeoPoint? = null
) {
    var status = status; private set
    var reminderSentAt = reminderSentAt; private set
    private val transitions = history.toMutableList()
    val history: List<StatusTransition> get() = transitions.toList()

    init {
        if (title.isBlank()) throw BusinessRuleException("Le titre est obligatoire")
        if (meetingPoint != null && meetingPoint.distanceKmTo(trail.start) > MAX_MEETING_POINT_DISTANCE_KM) {
            throw BusinessRuleException("Le point de rencontre doit être à au plus $MAX_MEETING_POINT_DISTANCE_KM km du départ du sentier")
        }
    }

    /** Point de rencontre choisi par l'organisateur, sinon le point de départ du sentier. */
    val effectiveMeetingPoint: GeoPoint get() = meetingPoint ?: trail.start

    fun isOrganizedBy(userId: UUID): Boolean = organizerId == userId
    fun hasStarted(now: LocalDateTime): Boolean = !now.isBefore(schedule.start)
    fun isCompleted(now: LocalDateTime): Boolean = status != HikeStatus.CANCELLED && !now.isBefore(schedule.end)
    fun isDeadlinePassed(now: LocalDateTime): Boolean = !now.isBefore(schedule.registrationDeadline)
    fun isListed(): Boolean = status == HikeStatus.OPEN || status == HikeStatus.FULL

    /** Inscriptions et annulations d'inscription permises. */
    fun acceptsRegistrationChanges(now: LocalDateTime): Boolean = isListed() && !isDeadlinePassed(now)

    /** Consigne la création (appelée par la fabrique). */
    fun recordCreation(by: Actor, now: LocalDateTime) {
        transitions.add(StatusTransition(null, status, by, now))
    }

    fun markFull(now: LocalDateTime) {
        if (status != HikeStatus.OPEN) throw BusinessRuleException("Seule une randonnée ouverte devient complète")
        transition(HikeStatus.FULL, Actor.SYSTEM, now)
    }

    fun reopen(now: LocalDateTime) {
        if (status != HikeStatus.FULL) throw BusinessRuleException("Seule une randonnée complète redevient ouverte")
        transition(HikeStatus.OPEN, Actor.SYSTEM, now)
    }

    fun close(now: LocalDateTime) {
        if (!isListed()) throw BusinessRuleException("Seule une randonnée ouverte ou complète peut être fermée")
        if (!isDeadlinePassed(now)) throw BusinessRuleException("La date limite n'est pas atteinte")
        transition(HikeStatus.CLOSED, Actor.SYSTEM, now)
    }

    fun cancel(by: Actor, reason: String, now: LocalDateTime) {
        if (reason.isBlank()) throw BusinessRuleException("Le motif est obligatoire")
        if (status == HikeStatus.CANCELLED) throw BusinessRuleException("Randonnée déjà annulée")
        if (hasStarted(now)) throw BusinessRuleException("La randonnée a commencé")
        transition(HikeStatus.CANCELLED, by, now, reason)
    }

    fun markReminderSent(now: LocalDateTime) {
        if (status == HikeStatus.CANCELLED) throw BusinessRuleException("Randonnée annulée")
        if (hasStarted(now)) throw BusinessRuleException("La randonnée a commencé")
        if (reminderSentAt != null) throw BusinessRuleException("Rappel déjà envoyé")
        reminderSentAt = now
    }

    companion object {
        const val MAX_MEETING_POINT_DISTANCE_KM = 10.0
    }

    private fun transition(to: HikeStatus, by: Actor, now: LocalDateTime, reason: String? = null) {
        transitions.add(StatusTransition(status, to, by, now, reason))
        status = to
    }
}
