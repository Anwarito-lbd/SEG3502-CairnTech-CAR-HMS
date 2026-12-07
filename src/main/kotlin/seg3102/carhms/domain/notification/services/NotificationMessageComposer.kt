package seg3102.carhms.domain.notification.services

import seg3102.carhms.domain.hike.valueobjects.MeetingPoint
import seg3102.carhms.domain.notification.valueobjects.EmailMessage
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class NotificationMessageComposer {
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun confirmation(recipientEmail: String, hikeTitle: String): EmailMessage =
        EmailMessage(
            recipientEmail = recipientEmail,
            subject = "Confirmation d'inscription : $hikeTitle",
            body = "Votre inscription à la randonnée « $hikeTitle » est confirmée (CONFIRMED)."
        )

    fun waitlisted(recipientEmail: String, hikeTitle: String, position: Int): EmailMessage =
        EmailMessage(
            recipientEmail = recipientEmail,
            subject = "Liste d'attente (position $position) : $hikeTitle",
            body = "La randonnée « $hikeTitle » est complète. Vous êtes inscrit en liste d'attente en position $position."
        )

    fun promoted(recipientEmail: String, hikeTitle: String): EmailMessage =
        EmailMessage(
            recipientEmail = recipientEmail,
            subject = "Confirmation automatique (repêchage) : $hikeTitle",
            body = "Une place s'est libérée : votre inscription à la randonnée « $hikeTitle » est désormais confirmée (CONFIRMED)."
        )

    fun waitlistExpired(recipientEmail: String, hikeTitle: String): EmailMessage =
        EmailMessage(
            recipientEmail = recipientEmail,
            subject = "Clôture des inscriptions : $hikeTitle",
            body = "Les inscriptions pour la randonnée « $hikeTitle » sont closes. Votre demande en liste d'attente a expiré (WAITLIST_EXPIRED)."
        )

    fun hikeCancelled(recipientEmail: String, hikeTitle: String, reason: String): EmailMessage =
        EmailMessage(
            recipientEmail = recipientEmail,
            subject = "Annulation de la randonnée : $hikeTitle",
            body = "La randonnée « $hikeTitle » a été annulée. Motif : $reason"
        )

    fun hikeReminder(
        recipientEmail: String,
        hikeTitle: String,
        trailName: String,
        startDateTime: LocalDateTime,
        meetingPoint: MeetingPoint,
        forecast: WeatherForecast?
    ): EmailMessage {
        val dateStr = startDateTime.format(dateFormatter)
        val timeStr = startDateTime.format(timeFormatter)
        val baseBody = buildString {
            appendLine("Rappel de randonnée : $hikeTitle")
            appendLine("Date : $dateStr")
            appendLine("Heure : $timeStr")
            appendLine("Sentier : $trailName")
            appendLine("Point de rassemblement (GPS) : ${meetingPoint.latitude}, ${meetingPoint.longitude}")
            if (forecast != null && forecast.hasWarning()) {
                val conditions = buildList {
                    if (forecast.rainExpected) add("pluie")
                    if (forecast.snowExpected) add("neige")
                }.joinToString(" et ")
                val detail = forecast.summary.ifBlank { conditions }
                appendLine()
                appendLine("[AVERTISSEMENT MÉTÉOROLOGIQUE] Prévision de $conditions ($detail). Prévoyez un équipement adapté.")
            }
        }.trim()

        return EmailMessage(
            recipientEmail = recipientEmail,
            subject = "Rappel J-1 : $hikeTitle ($dateStr à $timeStr)",
            body = baseBody
        )
    }

    fun certificationAlert(recipientEmail: String, hikeTitle: String, leaderName: String): EmailMessage =
        EmailMessage(
            recipientEmail = recipientEmail,
            subject = "Alerte certification invalide : $hikeTitle",
            body = "La randonnée « $hikeTitle » a été suspendue (SUSPENDED_NO_LEADER) car la certification de l'organisateur $leaderName n'est plus valide."
        )

    fun skillLevelWarning(recipientEmail: String, hikeTitle: String): EmailMessage =
        EmailMessage(
            recipientEmail = recipientEmail,
            subject = "Avertissement de niveau d'habileté : $hikeTitle",
            body = "Votre niveau d'habileté a été abaissé. Vous demeurez inscrit à la randonnée « $hikeTitle », dont la difficulté dépasse désormais votre niveau autorisé."
        )
}
