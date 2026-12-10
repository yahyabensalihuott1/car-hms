package seg3x02.carhms.application.usecases.implementation

import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.services.WeatherService
import seg3x02.carhms.application.usecases.SendHikeReminder
import seg3x02.carhms.domain.hike.facade.HikeFacade
import seg3x02.carhms.domain.hiker.facade.HikerFacade
import seg3x02.carhms.domain.notification.facade.NotificationFacade
import seg3x02.carhms.domain.notification.valueobjects.HikeReminderDetails
import seg3x02.carhms.domain.registration.facade.RegistrationFacade
import seg3x02.carhms.domain.weather.valueobjects.Forecast
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class SendHikeReminderImpl(
    private val hikerFacade: HikerFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val notificationFacade: NotificationFacade,
    private val weatherService: WeatherService,
    private val emailService: EmailService,
    private val clock: Clock
) : SendHikeReminder {

    override fun sendHikeReminders(hikeId: UUID): Boolean = attempt {
        val now = LocalDateTime.now(clock)
        val hike = hikeFacade.getHike(hikeId) ?: refuse("Randonnée inconnue")
        // Refuse une randonnée annulée, commencée ou déjà rappelée ; garantit un seul envoi.
        hikeFacade.markReminderSent(hike.id, now)

        val forecast: Forecast? = try {
            weatherService.forecastAt(hike.trail.latitude, hike.trail.longitude, hike.schedule.start.toLocalDate())
        } catch (e: Exception) {
            null // service indisponible : le rappel part sans avertissement
        }
        val details = HikeReminderDetails(hike.title, hike.schedule.start, hike.trail.name, hike.trail.startingPoint)

        registrationFacade.confirmedRegistrations(hike.id).forEach { registration ->
            hikerFacade.getHiker(registration.hikerId)?.let { hiker ->
                val notification = notificationFacade.prepareReminder(recipientOf(hiker), details, forecast, now)
                deliver(notification, emailService, notificationFacade, now)
            }
        }
        true
    } ?: false
}
