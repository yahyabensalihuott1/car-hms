package seg3x02.carhms.stubs

import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.services.PasswordHasher
import seg3x02.carhms.application.services.WeatherService
import seg3x02.carhms.domain.common.events.DomainEvent
import seg3x02.carhms.domain.common.events.DomainEventEmitter
import seg3x02.carhms.domain.weather.valueobjects.Forecast
import seg3x02.carhms.domain.weather.valueobjects.Precipitation
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Émetteur d'événements de domaine (stub) : conserve les événements émis. */
class DomainEventEmitterStub : DomainEventEmitter {
    val events = mutableListOf<DomainEvent>()
    override fun emit(event: DomainEvent) {
        events.add(event)
    }

    inline fun <reified T : DomainEvent> emitted(): List<T> = events.filterIsInstance<T>()
}

data class SentEmail(val to: String, val subject: String, val body: String)

/** Service de courriel (stub) : conserve les courriels « envoyés ». */
class EmailServiceStub : EmailService {
    val sent = mutableListOf<SentEmail>()
    override fun send(to: String, subject: String, body: String) {
        sent.add(SentEmail(to, subject, body))
    }

    fun to(email: String) = sent.filter { it.to == email }
}

/** Service météo (stub) : prévision configurable ou indisponibilité simulée. */
class WeatherServiceStub : WeatherService {
    var precipitation = Precipitation.NONE
    var available = true

    override fun forecastAt(latitude: Double, longitude: Double, date: LocalDate): Forecast {
        if (!available) throw IllegalStateException("Service météorologique indisponible")
        return Forecast(date, precipitation)
    }
}

class PasswordHasherStub : PasswordHasher {
    override fun hash(rawPassword: String) = "hash:$rawPassword"
}

/** Horloge de test réglable. */
class TestClock(var now: LocalDateTime, private val zone: ZoneId = ZoneId.of("America/Toronto")) : Clock() {
    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = TestClock(now, zone)
    override fun instant(): Instant = now.atZone(zone).toInstant()
}
