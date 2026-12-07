package seg3102.carhms.infrastructure.external

import com.fasterxml.jackson.databind.JsonNode
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import seg3102.carhms.application.services.WeatherPort
import seg3102.carhms.application.services.WeatherServiceUnavailableException
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import java.net.URI
import java.time.Duration
import java.time.LocalDateTime
import java.util.Locale

/**
 * Adaptateur du service météo gratuit Open-Meteo (https://open-meteo.com, sans clé d'API).
 *
 * Toute erreur (adresse injoignable, délai dépassé, réponse inattendue) est traduite en
 * [WeatherServiceUnavailableException] : la façade de notification envoie alors le rappel sans alerte météo.
 * [baseUrl] est modifiable à l'exécution (page Administration) pour démontrer la panne sans redéployer.
 */
@Component
class OpenMeteoWeatherAdapter(
    @Value("\${carhms.weather.base-url}") initialBaseUrl: String
) : WeatherPort {
    val defaultBaseUrl: String = initialBaseUrl.trim()

    @Volatile
    var baseUrl: String = defaultBaseUrl

    private val client: RestClient = RestClient.builder()
        .requestFactory(
            SimpleClientHttpRequestFactory().apply {
                setConnectTimeout(Duration.ofSeconds(4))
                setReadTimeout(Duration.ofSeconds(4))
            }
        )
        .build()

    override fun forecast(meetingPoint: MeetingPoint, startDateTime: LocalDateTime): WeatherForecast {
        try {
            val body = client.get().uri(URI.create(requestUrl(meetingPoint, startDateTime))).retrieve()
                .body(JsonNode::class.java)
                ?: throw WeatherServiceUnavailableException("Réponse météo vide")
            return interpret(body, startDateTime)
        } catch (ex: WeatherServiceUnavailableException) {
            throw ex
        } catch (ex: Exception) {
            throw WeatherServiceUnavailableException("Service météo indisponible : ${ex.javaClass.simpleName}")
        }
    }

    private fun requestUrl(point: MeetingPoint, start: LocalDateTime): String {
        val root = baseUrl.trim().substringBefore('?')
        val date = start.toLocalDate()
        return root +
            "?latitude=${point.latitude}&longitude=${point.longitude}" +
            "&daily=weather_code,precipitation_sum,rain_sum,snowfall_sum" +
            "&timezone=America%2FToronto&start_date=$date&end_date=$date"
    }

    private fun interpret(body: JsonNode, start: LocalDateTime): WeatherForecast {
        val daily = body.path("daily")
        val codes = daily.path("weather_code")
        if (!codes.isArray || codes.size() == 0 || codes.get(0).isNull) {
            throw WeatherServiceUnavailableException("Prévision absente pour le ${start.toLocalDate()}")
        }
        val code = codes.get(0).asInt()
        val rainMm = daily.path("rain_sum").path(0).asDouble(0.0)
        val snowCm = daily.path("snowfall_sum").path(0).asDouble(0.0)
        val rain = code in 51..67 || code in 80..82 || code in 95..99 || rainMm > 0.0
        val snow = code in 71..77 || code in 85..86 || snowCm > 0.0
        return WeatherForecast(
            forecastAt = start,
            rainExpected = rain,
            snowExpected = snow,
            summary = summary(code, rainMm, snowCm)
        )
    }

    private fun summary(code: Int, rainMm: Double, snowCm: Double): String {
        val rain = "%.1f".format(Locale.ROOT, rainMm)
        val snow = "%.1f".format(Locale.ROOT, snowCm)
        return when (code) {
            0 -> "Ciel dégagé"
            1, 2, 3 -> "Nuageux"
            45, 48 -> "Brouillard"
            in 51..67, in 80..82 -> "Pluie prévue ($rain mm)"
            in 71..77, 85, 86 -> "Neige prévue ($snow cm)"
            in 95..99 -> "Orages prévus ($rain mm)"
            else -> "Code météo $code"
        }
    }
}
