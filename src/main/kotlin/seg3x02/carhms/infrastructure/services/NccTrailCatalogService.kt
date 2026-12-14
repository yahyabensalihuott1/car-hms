package seg3x02.carhms.infrastructure.services

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import org.springframework.web.client.body
import seg3x02.carhms.application.dtos.queries.TrailRecordDto
import seg3x02.carhms.application.dtos.responses.GeoPointDto
import seg3x02.carhms.application.services.TrailCatalogService
import java.text.Normalizer
import java.time.Duration

/**
 * Couche anticorruption vers les données ouvertes de la CCN (ArcGIS, couche « Paths and Trails »).
 *
 * - Les segments du parc de la Gatineau sont regroupés par nom de sentier.
 * - Les valeurs de la CCN sont traduites dans le vocabulaire du club (difficulté, saison, randonnée permise).
 * - Si l'API est injoignable, une réplication des mêmes données, livrée avec l'application
 *   (resources/ncc/gatineau-park-trails.geojson), est utilisée (carhms.ncc.fallback-to-snapshot).
 */
@Component
class NccTrailCatalogService(
    private val objectMapper: ObjectMapper,
    @Value("\${carhms.ncc.base-url}") baseUrl: String,
    @Value("\${carhms.ncc.timeout-seconds:15}") timeoutSeconds: Long,
    @Value("\${carhms.ncc.fallback-to-snapshot:true}") private val fallbackToSnapshot: Boolean
) : TrailCatalogService {

    private val client = restClient(baseUrl, Duration.ofSeconds(timeoutSeconds))

    override fun fetchTrails(): List<TrailRecordDto> {
        val geoJson = try {
            client.get()
                .uri { b ->
                    b.path(LAYER_PATH)
                        .queryParam("where", WHERE)
                        .queryParam("outFields", FIELDS)
                        .queryParam("outSR", 4326)
                        .queryParam("orderByFields", "OBJECTID")
                        .queryParam("resultRecordCount", 2000)
                        .queryParam("f", "geojson")
                        .build()
                }
                .retrieve()
                .body<JsonNode>()
                ?.takeIf { it.path("features").size() > 0 }
                ?: throw IllegalStateException("Réponse de la CCN vide")
        } catch (e: Exception) {
            if (!fallbackToSnapshot) throw IllegalStateException("API de la CCN indisponible", e)
            externalLog.warn("API de la CCN indisponible ({}), utilisation de la réplication locale", e.message)
            objectMapper.readTree(ClassPathResource(SNAPSHOT).inputStream)
        }
        return translate(geoJson)
    }

    /** Traduction CCN → club : un enregistrement par sentier nommé. */
    internal fun translate(geoJson: JsonNode): List<TrailRecordDto> {
        val segments = geoJson.path("features").mapNotNull { f ->
            val p = f.path("properties")
            val name = trailName(p) ?: return@mapNotNull null
            val lines = lines(f.path("geometry"))
            if (lines.isEmpty()) return@mapNotNull null
            Segment(name, p.path("DIFFICULTY").asText(""), p.path("SEASON").asText(""), p.path("SECTOR").asText(""),
                p.path("HIKING").asText("") == "Y", lines)
        }
        return segments.groupBy { it.name }.map { (name, parts) ->
            TrailRecordDto(
                nccId = "GP-" + slug(name),
                name = name,
                difficulty = parts.map { difficultyOf(it.difficulty) }.maxBy { RANK.getValue(it) },
                season = seasonOf(parts.map { it.season }),
                sector = parts.map { it.sector.trim() }.filter { it.isNotEmpty() && !it.equals("N/A", true) }
                    .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key?.let(::titleCase) ?: "Parc de la Gatineau",
                hikingAllowed = parts.any { it.hiking },
                startingPointName = "Départ du sentier $name",
                route = parts.flatMap { it.lines }
            )
        }.sortedBy { it.name }
    }

    private data class Segment(
        val name: String, val difficulty: String, val season: String, val sector: String,
        val hiking: Boolean, val lines: List<List<GeoPointDto>>
    )

    private fun trailName(p: JsonNode): String? {
        val fr = p.path("TRAIL_NAME_FR").asText("").trim()
        val en = p.path("TRAIL_NAME").asText("").trim()
        val name = listOf(fr, en).firstOrNull { it.isNotEmpty() && it != "N/A" && it != "null" } ?: return null
        return if (name.all { it.isDigit() || it.isUpperCase() && name.length <= 4 }) "Sentier $name" else name
    }

    /** Lignes GeoJSON en segments de points, en retirant les points à moins de 15 m du précédent. */
    private fun lines(geometry: JsonNode): List<List<GeoPointDto>> {
        val raw = when (geometry.path("type").asText()) {
            "LineString" -> listOf(geometry.path("coordinates"))
            "MultiLineString" -> geometry.path("coordinates").toList()
            else -> emptyList()
        }
        return raw.map { line ->
            val points = mutableListOf<GeoPointDto>()
            line.forEach { c ->
                val p = GeoPointDto(round(c.path(1).asDouble()), round(c.path(0).asDouble()))
                if (points.isEmpty() || distanceM(points.last(), p) >= 15.0) points.add(p)
            }
            val last = line.lastOrNull()?.let { GeoPointDto(round(it.path(1).asDouble()), round(it.path(0).asDouble())) }
            if (last != null && points.last() != last) points.add(last)
            points
        }.filter { it.size >= 2 }
    }

    private fun difficultyOf(ncc: String) = when {
        ncc.startsWith("Most Difficult") -> "VERY_DIFFICULT"
        ncc.startsWith("Difficult") -> "DIFFICULT"
        ncc.startsWith("Easy") -> "EASY"
        else -> "MODERATE" // « Unknown / Inconnu » : niveau intermédiaire par défaut (hypothèse)
    }

    private fun seasonOf(seasons: List<String>) = when {
        seasons.any { it.startsWith("Summer") } -> "SUMMER"
        seasons.isNotEmpty() && seasons.all { it.startsWith("Winter") } -> "WINTER"
        else -> "ALL_YEAR"
    }

    private fun round(v: Double) = Math.round(v * 1e6) / 1e6

    private fun distanceM(a: GeoPointDto, b: GeoPointDto): Double {
        val dLat = (b.latitude - a.latitude) * 111_320.0
        val dLon = (b.longitude - a.longitude) * 111_320.0 * Math.cos(Math.toRadians(a.latitude))
        return Math.sqrt(dLat * dLat + dLon * dLon)
    }

    private fun slug(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
        .uppercase().replace(Regex("[^A-Z0-9]+"), "-").trim('-')

    private fun titleCase(s: String) = s.lowercase().split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

    companion object {
        const val LAYER_PATH = "/WLyMuW006nKOfa5Z/ArcGIS/rest/services/NCC_Paths_and_Trails/FeatureServer/1/query"
        const val WHERE = "PORTFOLIO='Gatineau Park / Parc de la Gatineau'"
        const val FIELDS = "OBJECTID,TRAIL_NAME,TRAIL_NAME_FR,SEASON,DIFFICULTY,SECTOR,HIKING"
        const val SNAPSHOT = "ncc/gatineau-park-trails.geojson"
        private val RANK = mapOf("EASY" to 1, "MODERATE" to 2, "DIFFICULT" to 3, "VERY_DIFFICULT" to 4)
    }
}
