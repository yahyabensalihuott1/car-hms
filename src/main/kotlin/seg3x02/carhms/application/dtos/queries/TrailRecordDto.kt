package seg3x02.carhms.application.dtos.queries

import seg3x02.carhms.application.dtos.responses.GeoPointDto

/**
 * Sentier tel que fourni par le service externe de la CCN, déjà traduit dans le
 * vocabulaire du club par l'adaptateur (difficulté et saison par nom d'énumération).
 */
data class TrailRecordDto(
    val nccId: String,
    val name: String,
    val difficulty: String,
    val season: String,
    val sector: String,
    val hikingAllowed: Boolean,
    val startingPointName: String,
    val route: List<List<GeoPointDto>>
)
