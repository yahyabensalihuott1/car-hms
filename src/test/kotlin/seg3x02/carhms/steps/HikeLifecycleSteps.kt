package seg3x02.carhms.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Soit
import seg3x02.carhms.application.dtos.queries.HikeCancelDto
import seg3x02.carhms.domain.hike.valueobjects.HikeSchedule
import seg3x02.carhms.domain.hike.valueobjects.HikeStatus
import seg3x02.carhms.domain.registration.valueobjects.RegistrationStatus
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Contrats : cancel_hike, close_hike. */
class HikeLifecycleSteps(private val world: CarHmsWorld) {

    // ----- Annuler une randonnée -----

    @Soit("une randonnée {texte} organisée par {texte}, qui n'a pas commencé")
    fun aHikeOrganizedBy(hike: String, organizer: String) {
        world.givenOrganizer(organizer)
        world.givenHike(hike, organizer = organizer, start = world.now.plusDays(5), deadline = world.now.plusDays(3))
    }

    @Soit("{texte} y a une inscription {texte}")
    fun hasRegistrationInCurrentHike(hiker: String, status: String) {
        world.givenRegistration(hiker, world.currentHikeName!!, Labels.registrationStatus(status))
    }

    @Soit("{texte} et {texte} y ont une inscription {texte}")
    fun bothHaveRegistration(a: String, b: String, status: String) {
        world.givenRegistration(a, world.currentHikeName!!, Labels.registrationStatus(status))
        world.givenRegistration(b, world.currentHikeName!!, Labels.registrationStatus(status))
    }

    @Soit("{texte} y est en liste d'attente")
    fun isWaitlistedInCurrentHike(hiker: String) {
        world.givenRegistration(hiker, world.currentHikeName!!, RegistrationStatus.WAITLISTED)
    }

    @Soit("{texte} a commencé")
    fun hikeHasStarted(hike: String) {
        val h = world.hike(hike)
        val start = world.now.minusHours(1)
        world.replaceHike(h, status = HikeStatus.CLOSED, schedule = HikeSchedule(start, 180, start.minusDays(2)))
    }

    @Soit("un organisateur connecté {texte} qui n'organise pas {texte}")
    fun anotherOrganizer(name: String, hike: String) {
        world.givenOrganizer(name)
        assertTrue(!world.hike(hike).isOrganizedBy(world.userId(name)))
    }

    @Quand("{texte} annule {texte} avec le motif {texte}")
    fun cancelsWithReason(requester: String, hike: String, reason: String) {
        world.lastReason = reason
        world.lastResult = world.cancelHike.cancelHike(HikeCancelDto(world.userId(requester), world.hikes[hike]!!, reason))
    }

    @Quand("{texte} annule {texte} sans motif")
    fun cancelsWithoutReason(requester: String, hike: String) {
        world.lastResult = world.cancelHike.cancelHike(HikeCancelDto(world.userId(requester), world.hikes[hike]!!, ""))
    }

    @Alors("l'annulation est consignée avec l'auteur {texte} et le motif")
    fun cancellationLoggedWithReason(author: String) {
        val last = world.currentHike().history.last()
        assertEquals(HikeStatus.CANCELLED, last.to)
        assertEquals(world.userId(author), last.actor.userId)
        assertEquals(world.lastReason, last.reason)
    }

    @Alors("l'annulation est consignée avec l'auteur {texte}")
    fun cancellationLogged(author: String) {
        val last = world.currentHike().history.last()
        assertEquals(HikeStatus.CANCELLED, last.to)
        assertEquals(world.userId(author), last.actor.userId)
    }

    @Alors("les inscriptions de {texte} et {texte} deviennent {texte}")
    fun registrationsBecome(a: String, b: String, status: String) {
        val expected = Labels.registrationStatus(status)
        assertEquals(expected, world.registrationOf(a, world.currentHikeName!!).status)
        assertEquals(expected, world.registrationOf(b, world.currentHikeName!!).status)
    }

    @Alors("{texte} et {texte} reçoivent un courriel indiquant le motif")
    fun bothReceiveReason(a: String, b: String) {
        listOf(a, b).forEach { name ->
            val mails = world.emailService.to(world.emailOf(name))
            assertTrue(mails.any { it.body.contains(world.lastReason!!) }, "Courriel avec motif attendu pour $name")
        }
    }

    // ----- Fermer une randonnée -----

    @Soit("une randonnée {texte} au statut {texte} dont la date limite est atteinte")
    fun aHikeWithReachedDeadline(hike: String, status: String) {
        world.givenHike(
            hike, status = Labels.hikeStatus(status),
            start = world.now.plusDays(1), deadline = world.now.minusHours(1)
        )
    }

    @Soit("une randonnée {texte} ouverte dont la date limite est dans {int} jours")
    fun aHikeWithFutureDeadline(hike: String, days: Int) {
        world.givenHike(hike, start = world.now.plusDays(days + 2L), deadline = world.now.plusDays(days.toLong()))
    }

    @Quand("le planificateur ferme {texte}")
    fun schedulerCloses(hike: String) {
        world.lastResult = world.closeHike.closeHike(world.hikes[hike]!!)
    }

    @Quand("un randonneur admissible s'inscrit à {texte}")
    fun eligibleHikerSignsUp(hike: String) {
        world.lastId = world.signUpForHike.signUpForHike(
            seg3x02.carhms.application.dtos.queries.SignUpDto(world.givenHiker("Admissible").id, world.hikes[hike]!!)
        )
    }

    @Alors("la fermeture est refusée")
    fun closingRefused() {
        assertEquals(false, world.lastResult)
    }
}
