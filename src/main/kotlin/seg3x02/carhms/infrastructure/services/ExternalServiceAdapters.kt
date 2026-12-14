package seg3x02.carhms.infrastructure.services

import com.fasterxml.jackson.databind.JsonNode
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.body
import seg3x02.carhms.application.services.EmailService
import seg3x02.carhms.application.services.PasswordHasher
import seg3x02.carhms.application.services.WeatherService
import seg3x02.carhms.domain.weather.valueobjects.Forecast
import seg3x02.carhms.domain.weather.valueobjects.Precipitation
import java.net.http.HttpClient
import java.time.Duration
import java.time.LocalDate

/** Client HTTP avec délais d'expiration courts : un service externe lent ne bloque pas le système. */
internal fun restClient(baseUrl: String, timeout: Duration): RestClient {
    val http = HttpClient.newBuilder().connectTimeout(timeout).followRedirects(HttpClient.Redirect.NORMAL).build()
    val factory = JdkClientHttpRequestFactory(http).apply { setReadTimeout(timeout) }
    return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build()
}

/**
 * Service météorologique : Open-Meteo (gratuit, sans clé). L'URL est configurable
 * (carhms.weather.base-url) : une URL invalide simule l'indisponibilité du service.
 */
@Component
class OpenMeteoWeatherService(
    @Value("\${carhms.weather.base-url}") baseUrl: String,
    @Value("\${carhms.weather.timeout-seconds:4}") timeoutSeconds: Long
) : WeatherService {
    private val client = restClient(baseUrl, Duration.ofSeconds(timeoutSeconds))

    override fun forecastAt(latitude: Double, longitude: Double, date: LocalDate): Forecast {
        val json = client.get()
            .uri { b ->
                b.path("/v1/forecast")
                    .queryParam("latitude", latitude)
                    .queryParam("longitude", longitude)
                    .queryParam("daily", "precipitation_sum,rain_sum,snowfall_sum,weather_code")
                    .queryParam("timezone", "America/Toronto")
                    .queryParam("start_date", date)
                    .queryParam("end_date", date)
                    .build()
            }
            .retrieve()
            .body<JsonNode>() ?: throw IllegalStateException("Réponse météo vide")
        val daily = json.path("daily")
        val snow = daily.path("snowfall_sum").path(0).asDouble(0.0)
        val rain = daily.path("rain_sum").path(0).asDouble(0.0)
        val total = daily.path("precipitation_sum").path(0).asDouble(0.0)
        // H21 : pluie ou neige prévue pour la date (seuils pour ignorer les traces).
        val precipitation = when {
            snow >= 0.2 -> Precipitation.SNOW
            rain >= 0.5 || total >= 1.0 -> Precipitation.RAIN
            else -> Precipitation.NONE
        }
        return Forecast(date, precipitation, "pluie ${rain} mm, neige ${snow} cm")
    }
}

/** Service de courriel : SMTP (Mailpit dans Docker Compose ; tout serveur SMTP en production). */
@Component
class SmtpEmailService(
    private val mailSender: JavaMailSender,
    @Value("\${carhms.mail.from}") private val from: String
) : EmailService {
    override fun send(to: String, subject: String, body: String) {
        val message = SimpleMailMessage()
        message.from = from
        message.setTo(to)
        message.subject = subject
        message.text = body
        mailSender.send(message) // une MailException laisse le courriel dans la file de réessai
    }
}

/** Hachage des mots de passe avec BCrypt (Spring Security). */
@Component
class BCryptPasswordHasher(private val encoder: PasswordEncoder) : PasswordHasher {
    override fun hash(rawPassword: String): String = encoder.encode(rawPassword)
}

internal val externalLog = LoggerFactory.getLogger("seg3x02.carhms.external")
