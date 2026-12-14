package seg3x02.carhms.domain.reporting.valueobjects

import java.time.LocalDate
import java.util.UUID

data class ReportingPeriod(val from: LocalDate, val to: LocalDate) {
    init {
        require(!to.isBefore(from)) { "Période invalide" }
    }

    fun contains(date: LocalDate): Boolean = !date.isBefore(from) && !date.isAfter(to)
}

/** Ligne du rapport d'utilisation d'un sentier (lecture seule, calculée). */
data class TrailUsageReport(
    val trailId: UUID,
    val trailName: String,
    val period: ReportingPeriod,
    val hikeCount: Int,
    val confirmedParticipants: Int,
    val cancelledHikes: Int
)

/** Données d'une randonnée nécessaires au rapport (traduites depuis les sous-domaines Randonnées et Inscriptions). */
data class HikeUsageRecord(
    val trailId: UUID,
    val trailName: String,
    val date: LocalDate,
    val cancelled: Boolean,
    val confirmedParticipants: Int
)
