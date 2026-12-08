package seg3102.carhms.infrastructure.external

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import seg3102.carhms.application.services.WeatherPort
import seg3102.carhms.application.services.WeatherServiceUnavailableException
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.LocalDateTime
import java.util.Locale

@Component
class OpenMeteoWeatherAdapter(
    private val objectMapper: ObjectMapper,
    @Value("\${carhms.weather.base-url:https://api.open-meteo.com/v1/forecast}")
    private val baseUrl: String,
    @Value("\${carhms.weather.timeout-ms:4000}")
    private val timeoutMs: Long
) : WeatherPort {

    private val logger = LoggerFactory.getLogger(OpenMeteoWeatherAdapter::class.java)
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(timeoutMs))
        .build()

    override fun forecast(meetingPoint: MeetingPoint, startDateTime: LocalDateTime): WeatherForecast {
        val dateStr = startDateTime.toLocalDate().toString()
        val lat = String.format(Locale.US, "%.5f", meetingPoint.latitude)
        val lon = String.format(Locale.US, "%.5f", meetingPoint.longitude)
        val url = "$baseUrl?latitude=$lat&longitude=$lon&daily=weathercode,precipitation_sum,snowfall_sum,temperature_2m_max,temperature_2m_min&timezone=America%2FToronto&start_date=$dateStr&end_date=$dateStr"

        try {
            val request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMillis(timeoutMs))
                .GET()
                .build()

            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() !in 200..299) {
                throw WeatherServiceUnavailableException("Service météo indisponible (HTTP ${response.statusCode()}).")
            }

            val root: JsonNode = objectMapper.readTree(response.body())
            val daily = root.path("daily")
            val code = daily.path("weathercode").firstOrNull()?.asInt() ?: 0
            val precip = daily.path("precipitation_sum").firstOrNull()?.asDouble() ?: 0.0
            val snow = daily.path("snowfall_sum").firstOrNull()?.asDouble() ?: 0.0
            val tMax = daily.path("temperature_2m_max").firstOrNull()?.asDouble()
            val tMin = daily.path("temperature_2m_min").firstOrNull()?.asDouble()

            val rainExpected = code in setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) ||
                (precip > 0.5 && snow <= 0.1)
            val snowExpected = code in setOf(71, 73, 75, 77, 85, 86) || snow > 0.1

            val conditionFr = describeWmoCode(code)
            val tempStr = if (tMin != null && tMax != null) {
                " (${"%.0f".format(Locale.US, tMin)}°C à ${"%.0f".format(Locale.US, tMax)}°C)"
            } else {
                ""
            }
            val summary = "$conditionFr$tempStr — précipitations : ${"%.1f".format(Locale.US, precip)} mm"

            return WeatherForecast(
                forecastAt = startDateTime,
                rainExpected = rainExpected,
                snowExpected = snowExpected,
                summary = summary
            )
        } catch (ex: WeatherServiceUnavailableException) {
            logger.warn("Service météo injoignable ({}): {}", baseUrl, ex.message)
            throw ex
        } catch (ex: Exception) {
            logger.warn("Échec d'interrogation du service météo ({}): {}", baseUrl, ex.message)
            throw WeatherServiceUnavailableException("Impossible de joindre le service météorologique : ${ex.message}")
        }
    }

    private fun describeWmoCode(code: Int): String = when (code) {
        0 -> "Ciel dégagé"
        1, 2, 3 -> "Partiellement nuageux à couvert"
        45, 48 -> "Brouillard"
        51, 53, 55 -> "Bruine"
        56, 57 -> "Bruine verglaçante"
        61, 63, 65 -> "Pluie prévue"
        66, 67 -> "Pluie verglaçante"
        71, 73, 75, 77 -> "Neige prévue"
        80, 81, 82 -> "Averses de pluie"
        85, 86 -> "Averses de neige"
        95, 96, 99 -> "Orages et pluie"
        else -> "Conditions variables"
    }
}
