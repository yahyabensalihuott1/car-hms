package seg3x02.carhms.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Soit
import seg3x02.carhms.domain.hike.valueobjects.HikeStatus
import seg3x02.carhms.domain.weather.valueobjects.Precipitation
import java.time.format.DateTimeFormatter
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Contrat : send_hike_reminders. */
class ReminderSteps(private val world: CarHmsWorld) {

    private val warning = "Avertissement météo"

    @Soit("une randonnée {texte} non annulée qui a lieu demain à {int} h {int}")
    fun aHikeTomorrow(hike: String, hour: Int, minute: Int) {
        val start = world.now.toLocalDate().plusDays(1).atTime(hour, minute)
        world.givenHike(hike, trailName = "Lac-Pink", status = HikeStatus.CLOSED, start = start, deadline = start.minusDays(2))
    }

    @Soit("le service météorologique prévoit un temps ensoleillé au point de départ")
    fun sunny() {
        world.weatherService.precipitation = Precipitation.NONE
    }

    @Soit("le service météorologique prévoit {texte} au point de départ")
    fun precipitation(kind: String) {
        world.weatherService.precipitation = when (kind) {
            "pluie" -> Precipitation.RAIN
            "neige" -> Precipitation.SNOW
            else -> error("Précipitation inconnue : $kind")
        }
    }

    @Soit("le service météorologique est indisponible")
    fun weatherUnavailable() {
        world.weatherService.available = false
    }

    @Soit("les rappels de {texte} ont déjà été envoyés")
    fun remindersAlreadySent(hike: String) {
        val h = world.hike(hike)
        h.markReminderSent(world.now.minusHours(2))
        world.hikeRepository.save(h)
    }

    @Quand("le planificateur envoie les rappels de {texte}")
    fun schedulerSendsReminders(hike: String) {
        world.lastResult = world.sendHikeReminder.sendHikeReminders(world.hikes[hike]!!)
    }

    @Alors("{texte} et {texte} reçoivent un courriel avec la date, l'heure de début, le sentier et le point de départ")
    fun bothReceiveFullReminder(a: String, b: String) {
        val hike = world.currentHike()
        val date = hike.schedule.start.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        val time = hike.schedule.start.format(DateTimeFormatter.ofPattern("HH:mm"))
        listOf(a, b).forEach { name ->
            val mails = world.emailService.to(world.emailOf(name))
            assertEquals(1, mails.size, "Un rappel attendu pour $name")
            val body = mails.single().body
            listOf(date, time, hike.trail.name, hike.trail.startingPoint).forEach {
                assertTrue(body.contains(it), "Le rappel de $name doit contenir « $it »")
            }
        }
    }

    @Alors("le courriel ne contient pas d'avertissement météo")
    fun noWarning() {
        assertTrue(world.emailService.sent.isNotEmpty())
        assertTrue(world.emailService.sent.none { it.body.contains(warning) })
    }

    @Alors("{texte} ne reçoit pas de rappel")
    fun noReminderFor(name: String) {
        assertTrue(world.emailService.to(world.emailOf(name)).isEmpty())
    }

    @Alors("le courriel de rappel contient un avertissement météo")
    fun containsWarning() {
        assertTrue(world.emailService.sent.isNotEmpty())
        assertTrue(world.emailService.sent.all { it.body.contains(warning) })
    }

    @Alors("{texte} et {texte} reçoivent le rappel sans avertissement météo")
    fun bothReceiveWithoutWarning(a: String, b: String) {
        listOf(a, b).forEach { name ->
            val mails = world.emailService.to(world.emailOf(name))
            assertEquals(1, mails.size)
            assertTrue(!mails.single().body.contains(warning))
        }
    }

    @Alors("aucun courriel n'est envoyé")
    fun noEmail() {
        assertEquals(false, world.lastResult)
        assertTrue(world.emailService.sent.isEmpty())
    }

    @Alors("aucun nouveau courriel n'est envoyé")
    fun noNewEmail() {
        assertEquals(false, world.lastResult)
        assertTrue(world.emailService.sent.isEmpty())
    }
}
