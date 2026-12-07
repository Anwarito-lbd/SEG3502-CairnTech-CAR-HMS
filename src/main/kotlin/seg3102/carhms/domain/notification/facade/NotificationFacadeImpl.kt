package seg3102.carhms.domain.notification.facade

import seg3102.carhms.application.services.DomainEventPublisher
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.services.WeatherPort
import seg3102.carhms.application.services.WeatherServiceUnavailableException
import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.notification.events.NotificationFailed
import seg3102.carhms.domain.notification.events.NotificationSent
import seg3102.carhms.domain.notification.events.ReminderSent
import seg3102.carhms.domain.notification.factories.NotificationFactory
import seg3102.carhms.domain.notification.repositories.NotificationRepository
import seg3102.carhms.domain.notification.services.NotificationMessageComposer
import seg3102.carhms.domain.notification.valueobjects.EmailMessage
import seg3102.carhms.domain.notification.valueobjects.NotificationType
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class NotificationFacadeImpl(
    private val notificationFactory: NotificationFactory,
    private val notificationRepository: NotificationRepository,
    private val messageComposer: NotificationMessageComposer,
    private val emailService: EmailService,
    private val weatherPort: WeatherPort,
    private val eventPublisher: DomainEventPublisher,
    private val clock: Clock
) : NotificationFacade {

    override fun notifyConfirmationOrWaitlist(
        memberId: UUID,
        recipientEmail: String,
        hikeId: UUID,
        hikeTitle: String,
        confirmed: Boolean,
        waitlistPosition: Int?
    ) {
        val type = if (confirmed) NotificationType.REGISTRATION_CONFIRMED else NotificationType.WAITLISTED
        val email = if (confirmed) {
            messageComposer.confirmation(recipientEmail, hikeTitle)
        } else {
            messageComposer.waitlisted(recipientEmail, hikeTitle, waitlistPosition ?: 1)
        }
        dispatchSingle(memberId, hikeId, type, email, null)
    }

    override fun notifyPromotion(
        memberId: UUID,
        recipientEmail: String,
        hikeId: UUID,
        hikeTitle: String
    ) {
        val email = messageComposer.promoted(recipientEmail, hikeTitle)
        dispatchSingle(memberId, hikeId, NotificationType.WAITLIST_PROMOTED, email, null)
    }

    override fun notifyWaitlistExpired(
        memberId: UUID,
        recipientEmail: String,
        hikeId: UUID,
        hikeTitle: String
    ) {
        val email = messageComposer.waitlistExpired(recipientEmail, hikeTitle)
        dispatchSingle(memberId, hikeId, NotificationType.WAITLIST_EXPIRED, email, null)
    }

    override fun notifyHikeCancellation(
        memberId: UUID,
        recipientEmail: String,
        hikeId: UUID,
        hikeTitle: String,
        reason: String
    ) {
        val email = messageComposer.hikeCancelled(recipientEmail, hikeTitle, reason)
        dispatchSingle(memberId, hikeId, NotificationType.HIKE_CANCELLED, email, null)
    }

    override fun sendReminder(
        hikeId: UUID,
        hikeTitle: String,
        trailName: String,
        startDateTime: LocalDateTime,
        meetingPoint: MeetingPoint,
        participants: List<Pair<UUID, String>>
    ): ReminderDispatchSummary {
        val forecast: WeatherForecast? = try {
            weatherPort.forecast(meetingPoint, startDateTime)
        } catch (_: WeatherServiceUnavailableException) {
            null
        }

        val hasWarning = forecast?.hasWarning() == true
        val sentRecipients = mutableListOf<UUID>()

        for ((memberId, recipientEmail) in participants) {
            val email = messageComposer.hikeReminder(
                recipientEmail = recipientEmail,
                hikeTitle = hikeTitle,
                trailName = trailName,
                startDateTime = startDateTime,
                meetingPoint = meetingPoint,
                forecast = forecast
            )
            if (dispatchSingle(memberId, hikeId, NotificationType.HIKE_REMINDER, email, forecast)) {
                sentRecipients.add(memberId)
            }
        }

        if (sentRecipients.isNotEmpty()) {
            eventPublisher.publish(
                ReminderSent(
                    hikeId = hikeId,
                    recipientIds = sentRecipients.toList(),
                    weatherWarningIncluded = hasWarning,
                    occurredAt = LocalDateTime.now(clock)
                )
            )
        }

        return ReminderDispatchSummary(
            hikeId = hikeId,
            emailsSentCount = sentRecipients.size,
            weatherWarningIncluded = hasWarning,
            weatherForecastSummary = forecast?.summary?.takeIf { it.isNotBlank() }
        )
    }

    override fun alertAdministrator(
        hikeId: UUID,
        hikeTitle: String,
        leaderName: String,
        adminId: UUID,
        adminEmail: String
    ) {
        val email = messageComposer.certificationAlert(adminEmail, hikeTitle, leaderName)
        dispatchSingle(adminId, hikeId, NotificationType.CERTIFICATION_ALERT, email, null)
    }

    override fun notifySkillLevelWarning(
        memberId: UUID,
        recipientEmail: String,
        hikeId: UUID,
        hikeTitle: String
    ) {
        val email = messageComposer.skillLevelWarning(recipientEmail, hikeTitle)
        dispatchSingle(memberId, hikeId, NotificationType.SKILL_LEVEL_WARNING, email, null)
    }

    private fun dispatchSingle(
        recipientId: UUID,
        hikeId: UUID?,
        type: NotificationType,
        emailMessage: EmailMessage,
        weatherForecast: WeatherForecast?
    ): Boolean {
        val now = LocalDateTime.now(clock)
        val notification = notificationFactory.create(
            recipientId = recipientId,
            hikeId = hikeId,
            type = type,
            emailMessage = emailMessage,
            weatherForecast = weatherForecast,
            createdAt = now
        )
        notificationRepository.save(notification)

        return try {
            emailService.send(emailMessage)
            notification.markAsSent(LocalDateTime.now(clock))
            notificationRepository.save(notification)
            eventPublisher.publish(
                NotificationSent(
                    notificationId = notification.id,
                    recipientId = recipientId,
                    hikeId = hikeId,
                    type = type,
                    occurredAt = LocalDateTime.now(clock)
                )
            )
            true
        } catch (ex: RuntimeException) {
            notification.markAsFailed()
            notificationRepository.save(notification)
            eventPublisher.publish(
                NotificationFailed(
                    notificationId = notification.id,
                    recipientId = recipientId,
                    hikeId = hikeId,
                    type = type,
                    reason = ex.message ?: "Échec d'envoi du courriel",
                    occurredAt = LocalDateTime.now(clock)
                )
            )
            false
        }
    }
}
