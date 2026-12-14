package seg3x02.carhms.application.services

import seg3x02.carhms.domain.weather.valueobjects.Forecast
import java.time.LocalDate

/** Service de courriel externe (implémentation au livrable 3 ; stub dans les tests). */
interface EmailService {
    fun send(to: String, subject: String, body: String)
}

/**
 * Service météorologique externe (sous-domaine générique Météo).
 * Lance une exception si le service est indisponible.
 */
interface WeatherService {
    fun forecastAt(latitude: Double, longitude: Double, date: LocalDate): Forecast
}

/** Hachage des mots de passe (sera fourni par Spring Security au livrable 3). */
interface PasswordHasher {
    fun hash(rawPassword: String): String
}

/**
 * Service externe des sentiers de la CCN (ArcGIS). L'adaptateur traduit les données
 * de la CCN dans le vocabulaire du club. Lance une exception si la CCN est indisponible.
 */
interface TrailCatalogService {
    fun fetchTrails(): List<seg3x02.carhms.application.dtos.queries.TrailRecordDto>
}
