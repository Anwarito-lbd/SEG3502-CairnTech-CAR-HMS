package seg3102.carhms.contracts.steps

import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Étantdonné
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import seg3102.carhms.application.dtos.queries.SendHikeReminderDto
import seg3102.carhms.domain.identity.valueobjects.Role
import seg3102.carhms.domain.member.entities.LeaderCertification
import seg3102.carhms.domain.member.valueobjects.SkillLevel
import seg3102.carhms.domain.notification.valueobjects.WeatherForecast
import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class SendHikeReminderSteps(private val world: ContractWorld) {

    private var hikeTitle: String = "Tour du Belvédère"
    private var hikeStart: LocalDateTime = LocalDateTime.of(2026, 10, 25, 9, 0)

    @Étantdonné("une randonnée {string} planifiée le {string}")
    fun hikePlannedAt(title: String, dateTimeFrench: String) {
        hikeTitle = title
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd 'à' HH:mm")
        hikeStart = LocalDateTime.parse(dateTimeFrench, formatter)
    }

    @Et("la date actuelle est {string} \\(J-1\\)")
    fun currentDateDayBefore(dateStr: String) {
        world.clock.setDateTime(LocalDate.parse(dateStr).atTime(9, 0))
    }

    @Et("{int} randonneurs ont une inscription confirmée")
    fun confirmedParticipantsCount(count: Int) {
        world.ensureDefaultAdmin()
        val leader = world.createSeedMember(
            "Organisateur Rappel",
            skillLevel = SkillLevel.ADVANCED,
            certification = LeaderCertification("CERT-REM", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), SkillLevel.ADVANCED),
            roles = setOf(Role.HIKER, Role.HIKE_LEADER)
        )
        val trail = world.createSeedTrail("Sentier du Belvédère", DifficultyLevel.INTERMEDIATE)
        world.createSeedHike(
            title = hikeTitle,
            trail = trail,
            leader = leader,
            startDateTime = hikeStart,
            registrationDeadline = hikeStart.minusDays(2),
            capacity = count + 2,
            confirmedCount = count
        )
    }

    @Étantdonné("le service météo prévoit {string} au point de départ du sentier")
    fun weatherForecasts(summary: String) {
        val isRain = summary.contains("pluie", ignoreCase = true)
        val isSnow = summary.contains("neige", ignoreCase = true)
        world.weatherPort.unavailable = false
        world.weatherPort.nextForecast = WeatherForecast(
            forecastAt = hikeStart,
            rainExpected = isRain,
            snowExpected = isSnow,
            summary = summary
        )
    }

    @Étantdonné("le service météorologique externe est indisponible \\(erreur réseau\\)")
    fun weatherServiceUnavailable() {
        world.weatherPort.unavailable = true
    }

    @Étantdonné("la certification de l'organisateur de la randonnée est expirée avant le {string}")
    fun organizerCertificationExpiredBefore(dateStr: String) {
        val hike = world.hikeRepository.findById(world.currentHikeId!!)!!
        val leader = world.memberRepository.findById(hike.hikeLeaderId)!!
        val expiredDate = LocalDate.parse(dateStr).minusDays(3)
        leader.assignCertification(
            LeaderCertification(
                certificationNumber = "CERT-EXP-J1",
                issuedAt = LocalDate.of(2025, 1, 1),
                expiresAt = expiredDate,
                maximumLevel = SkillLevel.ADVANCED
            )
        )
        world.memberRepository.save(leader)
    }

    @Quand("le système déclenche l'envoi des rappels")
    fun systemTriggersReminders() {
        world.lastReminderResult = world.sendHikeReminderUseCase.sendHikeReminder(
            SendHikeReminderDto(hikeId = world.currentHikeId!!)
        )
    }

    @Alors("un courriel est envoyé aux {int} randonneurs confirmés")
    fun reminderEmailSentToParticipants(expectedCount: Int) {
        assertNotNull(world.lastReminderResult)
        assertEquals(expectedCount, world.lastReminderResult!!.emailsSentCount)
        assertEquals(expectedCount, world.emailService.sentEmails.size)
    }

    @Et("le courriel rappelle la date, l'heure, le sentier et le point de rassemblement")
    fun reminderContainsDetails() {
        assertTrue(world.emailService.sentEmails.isNotEmpty())
        val email = world.emailService.sentEmails.first()
        assertTrue(email.body.contains("2026-10-25"))
        assertTrue(email.body.contains("09:00"))
        assertTrue(email.body.contains("Sentier du Belvédère"))
        assertTrue(email.body.contains("Point de rassemblement"))
    }

    @Et("le courriel inclut un encadré d'avertissement météorologique de pluie")
    fun reminderIncludesRainWarning() {
        assertTrue(world.lastReminderResult!!.weatherWarningIncluded)
        val email = world.emailService.sentEmails.first()
        assertTrue(email.body.contains("AVERTISSEMENT MÉTÉOROLOGIQUE"))
        assertTrue(email.body.contains("pluie", ignoreCase = true))
    }

    @Alors("les {int} courriels de rappel sont tout de même expédiés aux participants")
    fun reminderSentDespiteWeatherOutage(expectedCount: Int) {
        assertNotNull(world.lastReminderResult)
        assertEquals(expectedCount, world.lastReminderResult!!.emailsSentCount)
        assertEquals(expectedCount, world.emailService.sentEmails.size)
    }

    @Et("les courriels ne contiennent pas d'avertissement météo")
    fun reminderHasNoWeatherWarning() {
        assertFalse(world.lastReminderResult!!.weatherWarningIncluded)
        assertTrue(world.emailService.sentEmails.none { it.body.contains("AVERTISSEMENT MÉTÉOROLOGIQUE") })
    }

    @Et("aucun courriel de rappel normal n'est envoyé aux participants")
    fun noNormalReminderSent() {
        assertNotNull(world.lastReminderResult)
        assertEquals(0, world.lastReminderResult!!.emailsSentCount)
        assertTrue(world.emailService.sentEmails.none { it.subject.startsWith("Rappel J-1") })
    }

    @Et("une alerte administrative est envoyée par courriel")
    fun adminAlertEmailSent() {
        val admin = world.ensureDefaultAdmin()
        assertTrue(
            world.emailService.sentEmails.any {
                it.recipientEmail == admin.email && it.body.contains("SUSPENDED_NO_LEADER")
            },
            "Une alerte administrative devait être envoyée par courriel à l'administrateur."
        )
    }
}
