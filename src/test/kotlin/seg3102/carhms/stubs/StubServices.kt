package seg3102.carhms.stubs

import seg3102.carhms.application.services.DomainEventPublisher
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.services.PasswordHasher
import seg3102.carhms.application.services.WeatherPort
import seg3102.carhms.application.services.WeatherServiceUnavailableException
import seg3102.carhms.domain.common.DomainEvent
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.notification.valueobjects.EmailMessage
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class StubDomainEventPublisher : DomainEventPublisher {
    private val _events = mutableListOf<DomainEvent>()
    val events: List<DomainEvent> get() = _events.toList()

    override fun publish(event: DomainEvent) {
        _events.add(event)
    }

    fun clear() = _events.clear()
}

class StubEmailService : EmailService {
    private val _sentEmails = mutableListOf<EmailMessage>()
    val sentEmails: List<EmailMessage> get() = _sentEmails.toList()

    override fun send(message: EmailMessage) {
        _sentEmails.add(message)
    }

    fun clear() = _sentEmails.clear()
}

class StubWeatherPort : WeatherPort {
    var unavailable: Boolean = false
    var nextForecast: WeatherForecast? = null

    override fun forecast(meetingPoint: MeetingPoint, startDateTime: LocalDateTime): WeatherForecast {
        if (unavailable) {
            throw WeatherServiceUnavailableException("Service météorologique externe indisponible (erreur réseau).")
        }
        return nextForecast ?: WeatherForecast(
            forecastAt = startDateTime,
            rainExpected = false,
            snowExpected = false,
            summary = "Ciel dégagé"
        )
    }

    fun reset() {
        unavailable = false
        nextForecast = null
    }
}

class MutableClock(
    initial: LocalDateTime = LocalDateTime.of(2026, 10, 15, 10, 0),
    private val zoneId: ZoneId = ZoneId.of("America/Toronto")
) : Clock() {
    private var currentInstant: Instant = initial.atZone(zoneId).toInstant()

    fun setDateTime(dateTime: LocalDateTime) {
        currentInstant = dateTime.atZone(zoneId).toInstant()
    }

    override fun getZone(): ZoneId = zoneId

    override fun withZone(zone: ZoneId): Clock =
        MutableClock(LocalDateTime.ofInstant(currentInstant, zone), zone)

    override fun instant(): Instant = currentInstant
}

/** Livrable 3 : hachage factice et déterministe pour les contrats (BCrypt est dans l'infrastructure). */
class StubPasswordHasher : PasswordHasher {
    override fun hash(rawPassword: String): String = "stub-hash:$rawPassword"
    override fun matches(rawPassword: String, hash: String): Boolean = hash == hash(rawPassword)
}
