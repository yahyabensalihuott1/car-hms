package seg3x02.carhms.domain.trail.valueobjects

import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import java.time.LocalDate
import java.time.Month

/** Saison d'ouverture d'un sentier, en mois inclusifs (peut chevaucher la fin de l'année). */
data class Season(val firstMonth: Month, val lastMonth: Month) {
    fun contains(date: LocalDate): Boolean {
        val m = date.monthValue
        val a = firstMonth.value
        val b = lastMonth.value
        return if (a <= b) m in a..b else m >= a || m <= b
    }

    companion object {
        val ALL_YEAR = Season(Month.JANUARY, Month.DECEMBER)
        val SUMMER = Season(Month.MAY, Month.OCTOBER)
        val WINTER = Season(Month.NOVEMBER, Month.APRIL)
    }
}

data class StartingPoint(val name: String, val latitude: Double, val longitude: Double) {
    val location: GeoPoint get() = GeoPoint(latitude, longitude)
}
