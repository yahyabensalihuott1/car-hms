package seg3x02.carhms.steps

import io.cucumber.java.ParameterType
import java.time.LocalDate

/** Types de paramètres des expressions Cucumber utilisés dans les contrats en français. */
class ParameterTypes {
    /** Texte entre guillemets français : « Lac Pink » (peut être vide). */
    @ParameterType("«\\s*([^»]*?)\\s*»")
    fun texte(value: String?): String = value ?: ""

    /** Coordonnée décimale avec un point (indépendante de la langue du contrat). */
    @ParameterType("-?\\d+\\.\\d+")
    fun coordonnee(value: String): Double = value.toDouble()

    @ParameterType("\\d{4}-\\d{2}-\\d{2}")
    fun date(value: String): LocalDate = LocalDate.parse(value)
}
