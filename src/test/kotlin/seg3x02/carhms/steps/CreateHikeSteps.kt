package seg3x02.carhms.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Soit
import seg3x02.carhms.application.dtos.queries.HikeCreateDto
import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hiker.valueobjects.MembershipStatus
import seg3x02.carhms.domain.trail.valueobjects.Season
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Contrat : create_hike. */
class CreateHikeSteps(private val world: CarHmsWorld) {

    private val defaultDate = LocalDate.of(2027, 6, 12)

    @Soit("le sentier CCN {texte} où la randonnée est permise, de difficulté {texte} et de saison {texte}")
    fun aTrail(name: String, difficulty: String, season: String) {
        world.givenTrail(name, Labels.difficulty(difficulty), Labels.season(season), hikingAllowed = true)
    }

    @Soit("le sentier CCN {texte} où la randonnée n'est pas permise")
    fun aTrailWithoutHiking(name: String) {
        world.givenTrail(name, TrailDifficulty.EASY, Season.ALL_YEAR, hikingAllowed = false)
    }

    @Soit("un organisateur connecté {texte} avec une adhésion {texte}")
    fun anOrganizer(name: String, membership: String) {
        world.givenHiker(name, status = Labels.membership(membership))
    }

    @Soit("{texte} a une certification valide jusqu'au {date} avec le niveau d'organisateur {texte}")
    fun hasCertification(name: String, expiry: LocalDate, level: String) {
        world.giveCertification(world.hiker(name), "CHR-$name", expiry, Labels.difficulty(level))
    }

    @Soit("la certification de {texte} expire le {date}")
    fun certificationExpires(name: String, expiry: LocalDate) {
        val hiker = world.hiker(name)
        val level = hiker.certification?.organizerLevel ?: TrailDifficulty.DIFFICULT
        world.giveCertification(hiker, "CHR-$name", expiry, level)
    }

    @Soit("un randonneur connecté {texte} sans certification")
    fun aHikerWithoutCertification(name: String) {
        world.givenHiker(name, status = MembershipStatus.ACTIVE)
    }

    @Quand("{texte} crée la randonnée {texte} sur {texte} le {date} à {int} h {int}, durée {int} minutes, date limite {date}, capacité {int}")
    fun createsFullHike(
        organizer: String, title: String, trail: String, date: LocalDate, hour: Int, minute: Int,
        duration: Int, deadline: LocalDate, capacity: Int
    ) {
        create(organizer, trail, date.atTime(hour, minute), deadline.atTime(23, 59), title, duration, capacity)
    }

    @Quand("{texte} crée une randonnée sur {texte} le {date}")
    fun createsOnDate(organizer: String, trail: String, date: LocalDate) {
        create(organizer, trail, date.atTime(9, 0))
    }

    @Quand("{texte} crée une randonnée sur {texte} le {date} avec la date limite {date}")
    fun createsWithDeadline(organizer: String, trail: String, date: LocalDate, deadline: LocalDate) {
        create(organizer, trail, date.atTime(9, 0), deadline.atTime(23, 59))
    }

    @Quand("{texte} crée une randonnée le {date} à {int} h {int} avec la date limite {date} à {int} h {int}")
    fun createsWithDeadlineTime(organizer: String, date: LocalDate, h: Int, m: Int, deadline: LocalDate, dh: Int, dm: Int) {
        create(organizer, "Lac-Pink", date.atTime(h, m), deadline.atTime(dh, dm))
    }

    @Quand("{texte} crée une randonnée sur {texte}")
    fun createsOnTrail(organizer: String, trail: String) {
        create(organizer, trail, defaultDate.atTime(9, 0))
    }

    @Quand("{texte} crée une randonnée sur {texte} avec {word} à {texte}")
    fun createsWithInvalidField(organizer: String, trail: String, field: String, value: String) {
        when (field) {
            "titre" -> create(organizer, trail, defaultDate.atTime(9, 0), title = value)
            "capacité" -> create(organizer, trail, defaultDate.atTime(9, 0), capacity = value.toInt())
            "durée" -> create(organizer, trail, defaultDate.atTime(9, 0), duration = value.toInt())
            else -> error("Champ inconnu : $field")
        }
    }

    @Quand("{texte} crée une randonnée sur {texte} avec le point de rencontre {coordonnee}, {coordonnee}")
    fun createsWithMeetingPoint(organizer: String, trail: String, latitude: Double, longitude: Double) {
        val trailId = world.trails[trail] ?: error("Sentier inconnu : $trail")
        val start = defaultDate.atTime(9, 0)
        world.lastId = world.createHike.createHike(
            HikeCreateDto(
                world.userId(organizer), trailId, "Randonnée de test", "Description", start, 120,
                start.minusDays(2), 10, latitude, longitude
            )
        )
    }

    @Alors("le point de rencontre de la randonnée est {coordonnee}, {coordonnee}")
    fun meetingPointIs(latitude: Double, longitude: Double) {
        val hike = world.hikeRepository.find(world.lastId!!)!!
        assertEquals(GeoPoint(latitude, longitude), hike.effectiveMeetingPoint)
    }

    @Alors("le point de rencontre de la randonnée est le point de départ du sentier")
    fun meetingPointIsTrailStart() {
        val hike = world.hikeRepository.find(world.lastId!!)!!
        assertNull(hike.meetingPoint)
        assertEquals(hike.trail.start, hike.effectiveMeetingPoint)
    }

    @Alors("la randonnée reçoit un identifiant unique")
    fun hikeHasId() {
        assertNotNull(world.lastId, "Refus : " + seg3x02.carhms.application.usecases.UseCaseOutcome.lastRefusalReason())
        assertNotNull(world.hikeRepository.find(world.lastId!!))
    }

    @Alors("son statut est {texte}")
    fun itsStatusIs(status: String) {
        assertEquals(Labels.hikeStatus(status), world.hikeRepository.find(world.lastId!!)!!.status)
    }

    @Alors("la transition est consignée avec l'auteur {texte}")
    fun transitionByAuthor(author: String) {
        val hike = world.hikeRepository.find(world.lastId!!)!!
        assertEquals(world.userId(author), hike.history.last().actor.userId)
    }

    @Alors("la création est refusée")
    fun creationRefused() {
        assertNull(world.lastId)
        assertEquals(0, world.hikeRepository.findAll().size)
    }

    private fun create(
        organizer: String,
        trail: String,
        start: LocalDateTime,
        deadline: LocalDateTime = start.minusDays(2),
        title: String = "Randonnée de test",
        duration: Int = 120,
        capacity: Int = 10
    ) {
        val trailId = world.trails[trail] ?: error("Sentier inconnu : $trail")
        world.lastId = world.createHike.createHike(
            HikeCreateDto(world.userId(organizer), trailId, title, "Description", start, duration, deadline, capacity)
        )
    }
}
