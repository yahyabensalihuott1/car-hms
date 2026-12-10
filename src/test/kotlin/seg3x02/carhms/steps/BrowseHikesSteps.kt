package seg3x02.carhms.steps

import io.cucumber.datatable.DataTable
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Soit
import seg3x02.carhms.application.dtos.queries.HikeSearchDto
import seg3x02.carhms.domain.common.valueobjects.Actor
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Contrats : browse_open_hikes, search_hikes, list_hikes_for_hiker. */
class BrowseHikesSteps(private val world: CarHmsWorld) {

    @Soit("les randonnées suivantes :")
    fun theFollowingHikes(table: DataTable) {
        table.asMaps().forEach { row ->
            val title = row.getValue("titre")
            val start = LocalDate.parse(row.getValue("date")).atTime(9, 0)
            world.givenHike(
                title, trailName = row.getValue("sentier"),
                status = Labels.hikeStatus(row.getValue("statut")),
                capacity = row.getValue("capacité").toInt(), start = start
            )
            world.fillConfirmed(title, row.getValue("confirmés").toInt())
        }
    }

    @Soit("les randonnées ouvertes suivantes :")
    fun theFollowingOpenHikes(table: DataTable) {
        table.asMaps().forEachIndexed { i, row ->
            val title = row.getValue("titre")
            val start = row["date"]?.let { LocalDate.parse(it).atTime(9, 0) } ?: world.now.plusDays(10L + i)
            world.givenHike(
                title, trailName = row["sentier"] ?: title,
                difficulty = row["difficulté"]?.let { Labels.difficulty(it) } ?: TrailDifficulty.MODERATE,
                start = start
            )
        }
    }

    @Soit("aucune randonnée n'est ouverte ou complète")
    fun noListedHike() {
        world.hikeRepository.findAll().filter { it.isListed() }.forEach {
            it.cancel(Actor.SYSTEM, "Mise en place du scénario", world.now)
        }
    }

    @Soit("un randonneur connecté de niveau {texte}")
    fun aHikerWithLevel(level: String) {
        world.givenHiker("Moi", skill = Labels.skill(level))
    }

    @Quand("un visiteur demande la liste des randonnées ouvertes")
    fun visitorListsOpenHikes() {
        world.lastList = world.browseHikes.listOpenHikes()
    }

    @Quand("on recherche les randonnées du sentier {texte}")
    fun searchByTrail(trail: String) {
        world.lastList = world.browseHikes.searchHikes(HikeSearchDto(trailName = trail))
    }

    @Quand("on recherche les randonnées du {date}")
    fun searchByDate(date: LocalDate) {
        world.lastList = world.browseHikes.searchHikes(HikeSearchDto(date = date))
    }

    @Quand("on recherche les randonnées de difficulté {texte}")
    fun searchByDifficulty(difficulty: String) {
        world.lastList = world.browseHikes.searchHikes(HikeSearchDto(difficulty = Labels.difficulty(difficulty).name))
    }

    @Quand("il demande les randonnées adaptées à son niveau")
    fun listForHiker() {
        world.lastList = world.browseHikes.listHikesForHiker(world.userId("Moi"))
    }

    @Alors("le système retourne {texte} puis {texte}")
    fun returnsInOrder(first: String, second: String) {
        assertEquals(listOf(first, second), world.lastList.map { it.title })
    }

    @Alors("le système retourne {texte} et {texte}")
    fun returnsBoth(a: String, b: String) {
        assertEquals(setOf(a, b), world.lastList.map { it.title }.toSet())
        assertEquals(2, world.lastList.size)
    }

    @Alors("le système retourne seulement {texte}")
    fun returnsOnly(title: String) {
        assertEquals(listOf(title), world.lastList.map { it.title })
    }

    @Alors("le système retourne les {int} randonnées")
    fun returnsCount(count: Int) {
        assertEquals(count, world.lastList.size)
    }

    @Alors("le système retourne une liste vide")
    fun returnsEmpty() {
        assertTrue(world.lastList.isEmpty())
    }

    @Alors("chaque randonnée affiche son sentier, son point de départ, son organisateur et ses places restantes")
    fun eachHikeShowsDetails() {
        assertTrue(world.lastList.isNotEmpty())
        world.lastList.forEach {
            assertTrue(it.trailName.isNotBlank() && it.startingPoint.isNotBlank() && it.organizerName.isNotBlank())
            assertTrue(it.remainingSpots >= 0)
        }
    }

    @Alors("{texte} affiche {int} place(s) restante(s)")
    fun showsRemainingSpots(title: String, spots: Int) {
        assertEquals(spots, world.lastList.single { it.title == title }.remainingSpots)
    }

    @Alors("la liste ne contient ni {texte} ni {texte}")
    fun listContainsNeither(a: String, b: String) {
        val titles = world.lastList.map { it.title }
        assertFalse(a in titles || b in titles)
    }
}
