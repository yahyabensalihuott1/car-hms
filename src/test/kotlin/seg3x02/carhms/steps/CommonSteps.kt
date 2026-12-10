package seg3x02.carhms.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Soit
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Étapes partagées par plusieurs contrats (statut d'une randonnée, utilisateurs connectés, transitions). */
class CommonSteps(private val world: CarHmsWorld) {

    @Soit("{texte} est {texte}")
    fun hikeHasStatus(hike: String, status: String) {
        val target = Labels.hikeStatus(status)
        if (world.hikes.containsKey(hike)) {
            world.replaceHike(world.hike(hike), status = target)
        } else {
            world.givenHike(hike, status = target)
        }
    }

    @Soit("un administrateur connecté")
    fun anAdministrator() {
        world.givenAdmin("Administrateur")
    }

    @Soit("un administrateur connecté {texte}")
    fun aNamedAdministrator(name: String) {
        world.givenAdmin(name)
    }

    @Soit("{texte} est connecté(e)")
    fun isLoggedIn(name: String) {
        world.givenHiker(name)
    }

    @Alors("{texte} devient {texte}")
    fun hikeBecomes(hike: String, status: String) {
        assertEquals(Labels.hikeStatus(status), world.hike(hike).status)
    }

    @Alors("{texte} reste {texte}")
    fun hikeRemains(hike: String, status: String) {
        assertEquals(Labels.hikeStatus(status), world.hike(hike).status)
    }

    @Alors("{texte} redevient {texte}")
    fun hikeBecomesAgain(hike: String, status: String) {
        assertEquals(Labels.hikeStatus(status), world.hike(hike).status)
    }

    @Alors("la transition est consignée avec l'acteur {texte}")
    fun transitionBySystem(actor: String) {
        assertEquals("Système", actor)
        val last = world.currentHike().history.last()
        assertTrue(last.actor.isSystem, "La dernière transition doit être faite par le système")
        assertEquals(world.currentHike().status, last.to)
    }

    @Alors("l'inscription est refusée")
    fun signUpRefused() {
        assertEquals(null, world.lastId)
    }

    @Alors("l'annulation est refusée")
    fun cancellationRefused() {
        assertEquals(false, world.lastResult)
    }

    @Alors("la mise à jour est refusée")
    fun updateRefused() {
        assertEquals(false, world.lastResult)
    }
}
