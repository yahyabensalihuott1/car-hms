package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.services.TrailCatalogService
import seg3x02.carhms.application.usecases.CloseHike
import seg3x02.carhms.application.usecases.RunScheduledTasks
import seg3x02.carhms.application.usecases.SendHikeReminder
import seg3x02.carhms.application.usecases.SynchronizeTrails
import seg3x02.carhms.domain.common.valueobjects.GeoPoint
import seg3x02.carhms.domain.common.valueobjects.TrailDifficulty
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hike.valueobjects.HikeStatus
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.trail.facade.TrailFacade
import seg3x02.carhms.domain.trail.valueobjects.Season
import seg3x02.carhms.domain.trail.valueobjects.StartingPoint
import java.time.Clock
import java.time.LocalDateTime

/**
 * Tâches du planificateur. Elles réutilisent les commandes Fermer une randonnée et
 * Envoyer un rappel, qui gardent toutes leurs règles (une randonnée non admissible est ignorée).
 */
class RunScheduledTasksImpl(
    private val hikeFacade: HikeFacade,
    private val notificationFacade: NotificationFacade,
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
    private val emailService: EmailService,
    private val clock: Clock
) : RunScheduledTasks {

    override fun closeDueHikes(): Int {
        val now = LocalDateTime.now(clock)
        return hikeFacade.allHikes()
            .filter { it.isListed() && it.isDeadlinePassed(now) }
            .count { closeHike.closeHike(it.id) }
    }

    override fun sendDueReminders(): Int {
        val tomorrow = LocalDateTime.now(clock).toLocalDate().plusDays(1)
        return hikeFacade.allHikes()
            .filter { it.status != HikeStatus.CANCELLED && it.reminderSentAt == null && it.schedule.start.toLocalDate() == tomorrow }
            .count { sendHikeReminder.sendHikeReminders(it.id) }
    }

    override fun retryUnsentNotifications(): Int {
        val now = LocalDateTime.now(clock)
        return notificationFacade.unsentNotifications().count { notification ->
            deliver(notification, emailService, notificationFacade, now)
            notificationFacade.unsentNotifications().none { it.id == notification.id }
        }
    }
}

class SynchronizeTrailsImpl(
    private val trailFacade: TrailFacade,
    private val trailCatalogService: TrailCatalogService,
    private val clock: Clock
) : SynchronizeTrails {

    private val log: System.Logger = System.getLogger("seg3x02.carhms.trails")

    override fun synchronizeTrails(): Int {
        val records = try {
            trailCatalogService.fetchTrails()
        } catch (e: RuntimeException) {
            // CCN indisponible : la copie locale existante continue d'être utilisée (H18).
            log.log(System.Logger.Level.WARNING, "Sentiers de la CCN indisponibles : ${e.message}")
            return -1
        }
        val now = LocalDateTime.now(clock)
        return records.count { record ->
            attempt {
                val route = record.route.map { segment -> segment.map { GeoPoint(it.latitude, it.longitude) } }
                    .filter { it.isNotEmpty() }
                val start = route.firstOrNull()?.firstOrNull() ?: refuse("Sentier sans tracé")
                trailFacade.importTrail(
                    nccId = record.nccId,
                    name = record.name,
                    difficulty = TrailDifficulty.valueOf(record.difficulty),
                    season = seasonOf(record.season),
                    startingPoint = StartingPoint(record.startingPointName, start.latitude, start.longitude),
                    sector = record.sector,
                    hikingAllowed = record.hikingAllowed,
                    route = route,
                    now = now
                )
            } != null
        }
    }

    private fun seasonOf(name: String) = when (name) {
        "SUMMER" -> Season.SUMMER
        "WINTER" -> Season.WINTER
        else -> Season.ALL_YEAR
    }
}
