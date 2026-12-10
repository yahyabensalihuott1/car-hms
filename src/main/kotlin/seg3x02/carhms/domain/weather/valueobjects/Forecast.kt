package seg3x02.carhms.domain.weather.valueobjects

import java.time.LocalDate

enum class Precipitation { NONE, RAIN, SNOW }

/** Prévision météo au point de départ d'un sentier pour une date. */
data class Forecast(val date: LocalDate, val precipitation: Precipitation, val summary: String = "") {
    val hasRainOrSnow: Boolean get() = precipitation != Precipitation.NONE
}
