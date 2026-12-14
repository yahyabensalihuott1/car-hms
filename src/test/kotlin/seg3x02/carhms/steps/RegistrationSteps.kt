package seg3x02.carhms.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Soit
import seg3x02.carhms.application.dtos.queries.CancelSignUpDto
import seg3x02.carhms.application.dtos.queries.SignUpDto
import seg3x02.carhms.domain.hike.valueobjects.HikeStatus
import seg3x02.carhms.domain.registration.valueobjects.RegistrationStatus
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Contrats : sign_up_for_hike, cancel_sign_up. */
class RegistrationSteps(private val world: CarHmsWorld) {

    // ----- Mise en place -----

    @Soit("un randonneur {texte} de niveau {texte} avec une adhésion {texte}")
    fun aHiker(name: String, level: String, membership: String) {
        world.givenHiker(name, skill = Labels.skill(level), status = Labels.membership(membership))
    }

    @Soit("une randonnée {texte} de difficulté {texte}, ouverte, de capacité {int}, dont la date limite n'est pas passée")
    fun anOpenHike(hike: String, difficulty: String, capacity: Int) {
        world.givenHike(hike, difficulty = Labels.difficulty(difficulty), capacity = capacity)
    }

    @Soit("une randonnée ouverte {texte} de difficulté {texte}")
    fun anotherOpenHike(hike: String, difficulty: String) {
        world.givenHike(hike, difficulty = Labels.difficulty(difficulty))
    }

    @Soit("une randonnée {texte} de capacité {int} dont la date limite n'est pas passée")
    fun aHikeWithCapacity(hike: String, capacity: Int) {
        world.givenHike(hike, capacity = capacity)
    }

    @Soit("{texte} a {int} inscription(s) confirmée(s)")
    fun hasConfirmed(hike: String, count: Int) {
        world.fillConfirmed(hike, count)
    }

    @Soit("{texte} est {texte} avec {int} inscription en liste d'attente")
    fun isFullWithWaitlist(hike: String, status: String, waitlisted: Int) {
        val h = world.hike(hike)
        world.fillConfirmed(hike, h.capacity.value)
        repeat(waitlisted) { world.givenRegistration("Attente${it + 1}", hike, RegistrationStatus.WAITLISTED) }
        world.replaceHike(h, status = Labels.hikeStatus(status))
    }

    @Soit("{texte} est {texte} avec les inscriptions confirmées de {texte} et {texte}")
    fun isFullWith(hike: String, status: String, a: String, b: String) {
        world.givenRegistration(a, hike, RegistrationStatus.CONFIRMED)
        world.givenRegistration(b, hike, RegistrationStatus.CONFIRMED)
        world.replaceHike(world.hike(hike), status = Labels.hikeStatus(status))
    }

    @Soit("{texte} est en liste d'attente en position {int}")
    fun isWaitlistedAt(hiker: String, position: Int) {
        world.givenRegistration(hiker, world.currentHikeName!!, RegistrationStatus.WAITLISTED)
        assertEquals(position, world.registrationFacade.waitlistPosition(world.registrationOf(hiker, world.currentHikeName!!).id))
    }

    @Soit("{texte} est {texte} avec {texte} en position {int} et {texte} en position {int} de la liste d'attente")
    fun isFullWithTwoWaitlisted(hike: String, status: String, first: String, p1: Int, second: String, p2: Int) {
        val h = world.hike(hike)
        world.fillConfirmed(hike, h.capacity.value)
        world.givenRegistration(first, hike, RegistrationStatus.WAITLISTED)
        world.givenRegistration(second, hike, RegistrationStatus.WAITLISTED)
        world.replaceHike(h, status = Labels.hikeStatus(status))
        assertEquals(p1, world.registrationFacade.waitlistPosition(world.registrationOf(first, hike).id))
        assertEquals(p2, world.registrationFacade.waitlistPosition(world.registrationOf(second, hike).id))
    }

    @Soit("{texte} a une inscription {texte} à {texte}")
    fun hasRegistration(hiker: String, status: String, hike: String) {
        world.givenRegistration(hiker, hike, Labels.registrationStatus(status))
    }

    @Soit("{texte} a déjà une inscription {texte} à {texte}")
    fun alreadyHasRegistration(hiker: String, status: String, hike: String) {
        world.givenRegistration(hiker, hike, Labels.registrationStatus(status))
    }

    @Soit("l'adhésion de {texte} a été mise à {texte}")
    fun membershipWasSet(hiker: String, status: String) {
        val h = world.hiker(hiker)
        h.changeMembershipStatus(Labels.membership(status))
        world.hikerRepository.save(h)
    }

    // ----- Commandes -----

    @Quand("{texte} s'inscrit à {texte}")
    fun signsUp(hiker: String, hike: String) {
        world.lastHikerName = hiker
        world.currentHikeName = hike
        world.lastId = world.signUpForHike.signUpForHike(SignUpDto(world.userId(hiker), world.hikes[hike]!!))
    }

    @Quand("l'organisateur de {texte} s'inscrit à sa propre randonnée")
    fun organizerSignsUpForOwnHike(hike: String) {
        val h = world.hike(hike)
        world.currentHikeName = hike
        world.lastId = world.signUpForHike.signUpForHike(SignUpDto(h.organizerId, h.id))
    }

    @Quand("{texte} annule son inscription à {texte}")
    fun cancelsOwnRegistration(hiker: String, hike: String) {
        val registration = world.registrationOf(hiker, hike)
        world.lastResult = world.cancelSignUp.cancelSignUp(CancelSignUpDto(world.userId(hiker), registration.id))
    }

    @Quand("{texte} tente d'annuler l'inscription de {texte}")
    fun triesToCancelOther(hiker: String, other: String) {
        val registration = world.registrationOf(other, world.currentHikeName!!)
        world.lastResult = world.cancelSignUp.cancelSignUp(CancelSignUpDto(world.userId(hiker), registration.id))
    }

    // ----- Vérifications -----

    @Alors("une inscription {texte} est créée avec l'heure d'inscription")
    fun registrationCreatedWithTime(status: String) {
        val registration = createdRegistration(status)
        assertEquals(world.now, registration.registeredAt)
    }

    @Alors("une inscription {texte} est créée")
    fun registrationCreated(status: String) {
        createdRegistration(status)
    }

    @Alors("une inscription {texte} est créée en position {int}")
    fun registrationCreatedAt(status: String, position: Int) {
        val registration = createdRegistration(status)
        assertEquals(position, world.registrationFacade.waitlistPosition(registration.id))
    }

    @Alors("un courriel de confirmation est envoyé à {texte}")
    fun confirmationSent(hiker: String) {
        assertTrue(world.emailService.to(world.emailOf(hiker)).any { it.subject.startsWith("Inscription confirmée") })
    }

    @Alors("un courriel indiquant la position {int} est envoyé à {texte}")
    fun positionSent(position: Int, hiker: String) {
        assertTrue(world.emailService.to(world.emailOf(hiker)).any { it.body.contains("position $position") })
    }

    @Alors("l'inscription de {texte} est {texte}")
    fun registrationIs(hiker: String, status: String) {
        assertEquals(Labels.registrationStatus(status), world.registrationOf(hiker, world.currentHikeName!!).status)
    }

    @Alors("l'inscription de {texte} devient {texte}")
    fun registrationBecomes(hiker: String, status: String) {
        assertEquals(Labels.registrationStatus(status), world.registrationOf(hiker, world.currentHikeName!!).status)
    }

    @Alors("un courriel est envoyé à {texte}")
    fun emailSentTo(hiker: String) {
        assertTrue(world.emailService.to(world.emailOf(hiker)).isNotEmpty())
    }

    @Alors("{texte} passe en position {int}")
    fun movesToPosition(hiker: String, position: Int) {
        assertEquals(position, world.registrationFacade.waitlistPosition(world.registrationOf(hiker, world.currentHikeName!!).id))
    }

    private fun createdRegistration(status: String) = run {
        assertNotNull(world.lastId, "L'inscription aurait dû être créée")
        val registration = world.registrationRepository.find(world.lastId!!)!!
        assertEquals(Labels.registrationStatus(status), registration.status)
        assertTrue(world.hike(world.currentHikeName!!).status != HikeStatus.CANCELLED)
        registration
    }
}
