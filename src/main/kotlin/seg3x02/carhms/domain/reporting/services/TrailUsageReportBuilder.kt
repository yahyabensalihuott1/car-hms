package seg3x02.carhms.domain.reporting.services

import seg3x02.carhms.domain.reporting.valueobjects.HikeUsageRecord
import seg3x02.carhms.domain.reporting.valueobjects.ReportingPeriod
import seg3x02.carhms.domain.reporting.valueobjects.TrailUsageReport

/**
 * Service de domaine : agrège l'utilisation des sentiers sur une période.
 * Une randonnée compte pour la période si elle commence dans la période ;
 * les participants comptés sont les inscriptions confirmées des randonnées non annulées.
 */
class TrailUsageReportBuilder {
    fun build(period: ReportingPeriod, hikes: List<HikeUsageRecord>): List<TrailUsageReport> =
        hikes.filter { period.contains(it.date) }
            .groupBy { it.trailId }
            .map { (trailId, records) ->
                val held = records.filterNot { it.cancelled }
                TrailUsageReport(
                    trailId = trailId,
                    trailName = records.first().trailName,
                    period = period,
                    hikeCount = held.size,
                    confirmedParticipants = held.sumOf { it.confirmedParticipants },
                    cancelledHikes = records.count { it.cancelled }
                )
            }
            .sortedWith(compareByDescending<TrailUsageReport> { it.confirmedParticipants }.thenBy { it.trailName })
}
