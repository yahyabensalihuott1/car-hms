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

/** Violation d'une règle d'affaires détectée par le domaine. */
class BusinessRuleException(message: String) : RuntimeException(message)
