package seg3x02.carhms.domain.common.valueobjects

import java.util.UUID

/**
 * Noyau partagé : concepts utilisés par plusieurs sous-domaines
 * (sentiers, randonnées, randonneurs, inscriptions).
 */
enum class TrailDifficulty(val rank: Int) {
    EASY(1), MODERATE(2), DIFFICULT(3), VERY_DIFFICULT(4);

    fun isAtMost(other: TrailDifficulty): Boolean = rank <= other.rank
}

/** Niveau d'habileté d'un randonneur ; il peut faire une randonnée d'au plus un niveau au-dessus du sien. */
enum class SkillLevel(val rank: Int) {
    BEGINNER(1), INTERMEDIATE(2), ADVANCED(3), EXPERT(4);

    fun canAttempt(difficulty: TrailDifficulty): Boolean = difficulty.rank <= rank + 1
}

/** Auteur d'une transition : un utilisateur, ou le système lorsque userId est nul. */
data class Actor(val userId: UUID?) {
    val isSystem: Boolean get() = userId == null

    companion object {
        val SYSTEM = Actor(null)
        fun user(id: UUID) = Actor(id)
    }
}

/** Point géographique (WGS 84), utilisé par les sentiers (tracé) et les randonnées (point de rencontre). */
data class GeoPoint(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "Coordonnées invalides" }
    }

    /** Distance orthodromique en kilomètres (formule de haversine). */
    fun distanceKmTo(other: GeoPoint): Double {
        val r = 6371.0
        val dLat = Math.toRadians(other.latitude - latitude)
        val dLon = Math.toRadians(other.longitude - longitude)
        val a = Math.sin(dLat / 2).let { it * it } +
            Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(other.latitude)) *
            Math.sin(dLon / 2).let { it * it }
        return 2 * r * Math.asin(Math.sqrt(a))
    }
}

/** Violation d'une règle d'affaires détectée par le domaine. */
class BusinessRuleException(message: String) : RuntimeException(message)
