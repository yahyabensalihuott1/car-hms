package seg3x02.carhms.domain.notification.services

import seg3x02.carhms.domain.notification.valueobjects.HikeReminderDetails
import seg3x02.carhms.domain.notification.valueobjects.MessageContent
import seg3x02.carhms.domain.notification.valueobjects.Recipient
import seg3x02.carhms.domain.weather.valueobjects.Forecast
import seg3x02.carhms.domain.weather.valueobjects.Precipitation
import java.time.format.DateTimeFormatter

/** Service de domaine : rédige le contenu des courriels du club. */
class MessageComposer {
    private val dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    fun signUpConfirmation(to: Recipient, hikeTitle: String) =
        MessageContent("Inscription confirmée : $hikeTitle", "Bonjour ${to.name}, votre place à « $hikeTitle » est confirmée.")

    fun waitlistNotice(to: Recipient, hikeTitle: String, position: Int) =
        MessageContent(
            "Liste d'attente : $hikeTitle",
            "Bonjour ${to.name}, « $hikeTitle » est complète. Vous êtes en position $position de la liste d'attente."
        )

    fun promotionNotice(to: Recipient, hikeTitle: String) =
        MessageContent("Place confirmée : $hikeTitle", "Bonjour ${to.name}, une place s'est libérée : votre inscription à « $hikeTitle » est confirmée.")

    fun cancellationNotice(to: Recipient, hikeTitle: String, reason: String) =
        MessageContent("Randonnée annulée : $hikeTitle", "Bonjour ${to.name}, « $hikeTitle » est annulée. Motif : $reason")

    fun reminder(to: Recipient, details: HikeReminderDetails, forecast: Forecast?): MessageContent {
        val warning = forecast?.hasRainOrSnow == true
        val body = buildString {
            appendLine("Bonjour ${to.name},")
            appendLine()
            appendLine("Rappel de votre randonnée « ${details.title} » :")
            appendLine("- Date : ${details.start.format(dateFormat)}")
            appendLine("- Heure de début : ${details.start.format(timeFormat)}")
            appendLine("- Sentier : ${details.trailName}")
            appendLine("- Point de départ : ${details.startingPoint}")
            if (warning) {
                val kind = if (forecast!!.precipitation == Precipitation.SNOW) "de la neige" else "de la pluie"
                appendLine()
                appendLine("Avertissement météo : $kind est prévue au point de départ. Prévoyez l'équipement adapté.")
            }
            appendLine()
            append("Bonne randonnée !")
        }
        return MessageContent("Rappel pour demain : ${details.title}", body, warning)
    }
}
