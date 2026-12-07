package seg3102.carhms.infrastructure.web

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import seg3102.carhms.application.dtos.queries.CloseBatchDto
import seg3102.carhms.application.dtos.queries.CloseHikeDto
import seg3102.carhms.application.dtos.queries.HikeSummaryDto
import seg3102.carhms.application.dtos.queries.HikerAdminDto
import seg3102.carhms.application.dtos.queries.RegisterCertificationDto
import seg3102.carhms.application.dtos.queries.ReminderBatchDto
import seg3102.carhms.application.dtos.queries.ReminderResultDto
import seg3102.carhms.application.dtos.queries.SendHikeReminderDto
import seg3102.carhms.application.dtos.queries.TrailUsageReportDto
import seg3102.carhms.application.dtos.queries.TrailUsageReportQueryDto
import seg3102.carhms.application.dtos.queries.UpdateMembershipStatusDto
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.application.usecases.ConsultHikes
import seg3102.carhms.application.usecases.GenerateTrailUsageReport
import seg3102.carhms.application.usecases.ListHikers
import seg3102.carhms.application.usecases.ScheduledHikeMaintenance
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.domain.common.DomainException
import seg3102.carhms.infrastructure.external.OpenMeteoWeatherAdapter
import java.time.LocalDate
import java.util.UUID

// Fonctions réservées au rôle ADMIN (règle sur le préfixe /api/admin dans SecurityConfig).
@RestController
@RequestMapping("/api/admin")
class AdminController(
    private val currentUser: CurrentUser,
    private val consultHikes: ConsultHikes,
    private val listHikers: ListHikers,
    private val updateHiker: UpdateHiker,
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
    private val maintenance: ScheduledHikeMaintenance,
    private val reports: GenerateTrailUsageReport,
    private val weather: OpenMeteoWeatherAdapter
) {
    @GetMapping("/hikes")
    fun hikes(): List<HikeSummaryDto> = consultHikes.manageable(currentUser.id())

    /** Déclenchement manuel de UC02 Fermer une randonnée (normalement fait par le planificateur). */
    @PostMapping("/hikes/{id}/close")
    fun closeOne(@PathVariable id: UUID): Boolean =
        closeHike.closeHike(CloseHikeDto(hikeId = id, closedBy = "ADMIN_MANUAL:${currentUser.id()}"))

    /** Déclenchement manuel de UC09 Envoyer un rappel (la randonnée doit avoir lieu demain). */
    @PostMapping("/hikes/{id}/reminder")
    fun remindOne(@PathVariable id: UUID): ReminderResultDto = sendHikeReminder.sendHikeReminder(SendHikeReminderDto(id))

    /** Exécute immédiatement la passe de fermeture du planificateur. */
    @PostMapping("/maintenance/close-due")
    fun closeDue(): CloseBatchDto = maintenance.closeDueHikes()

    /** Exécute immédiatement la passe de rappels du planificateur. */
    @PostMapping("/maintenance/send-reminders")
    fun remindDue(): ReminderBatchDto = maintenance.sendDueReminders()

    @GetMapping("/hikers")
    fun hikers(): List<HikerAdminDto> = listHikers.listHikers(currentUser.id())

    @PutMapping("/hikers/{id}/membership")
    fun membership(@PathVariable id: UUID, @RequestBody body: MembershipRequest): Boolean =
        updateHiker.updateMembershipStatus(UpdateMembershipStatusDto(id, body.status, currentUser.id()))

    @PostMapping("/hikers/{id}/certification")
    fun certification(@PathVariable id: UUID, @RequestBody body: CertificationRequest): Boolean =
        updateHiker.registerLeaderCertification(
            RegisterCertificationDto(
                hikerId = id,
                certificateNumber = body.certificateNumber.trim(),
                issueDate = body.issueDate,
                expirationDate = body.expirationDate,
                maxOrganizerLevel = body.maxOrganizerLevel,
                approvedBy = currentUser.id()
            )
        )

    /** UC12 Générer un rapport d'utilisation des sentiers. */
    @GetMapping("/reports/trail-usage")
    fun report(
        @RequestParam trailId: String,
        @RequestParam periodStart: LocalDate,
        @RequestParam periodEnd: LocalDate
    ): TrailUsageReportDto = reports.generate(TrailUsageReportQueryDto(trailId, periodStart, periodEnd, currentUser.id()))

    // ---- Démonstration de la panne du service météo (adaptateur d'infrastructure, hors domaine) ----

    @GetMapping("/weather")
    fun weather() = mapOf("baseUrl" to weather.baseUrl, "defaultBaseUrl" to weather.defaultBaseUrl)

    @PutMapping("/weather")
    fun updateWeather(@RequestBody body: WeatherUrlRequest): Map<String, String> {
        val url = body.baseUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            throw DomainException("L'adresse du service météo doit commencer par http:// ou https://")
        }
        weather.baseUrl = url
        return mapOf("baseUrl" to weather.baseUrl)
    }

    @PostMapping("/weather/reset")
    fun resetWeather(): Map<String, String> {
        weather.baseUrl = weather.defaultBaseUrl
        return mapOf("baseUrl" to weather.baseUrl)
    }
}
